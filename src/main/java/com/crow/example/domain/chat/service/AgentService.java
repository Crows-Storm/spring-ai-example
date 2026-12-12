package com.crow.example.domain.chat.service;

import com.crow.example.common.decorator.ChatResult;
import com.crow.example.common.decorator.MultiProviderModelRouter;
import com.crow.example.common.domain.chat.WorkSpace;
import com.crow.example.domain.chat.PausedState;
import com.crow.example.domain.chat.infrastructure.PauseStore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.*;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AgentService {

    private final ToolCallingManager toolCallingManager;
    private final DefaultToolService toolService;
    private final PauseStore pauseStore;
    private final MultiProviderModelRouter modelRouter;

    public ChatResult fastChat(String sessionID, String model, String message) {

        ChatClient.CallResponseSpec responseSpec = modelRouter.getChatClient(model).prompt()
                // NOTE: store a conversation need save by sessionService
                .advisors(SessionAdvisors.session(sessionID))
                .user(message)
                .call();
        if (responseSpec == null) {
            return new ChatResult.Answer(sessionID, "");
        }
        ChatResponse chatResponse = responseSpec.chatResponse();

        // mock a question and url in user message
//        UserMessage question = UserMessage.builder().part(TextPart.of("请检查这个PR有什么问题")).part(MediaPart.of(new Media(MediaType.TEXT_HTML, URI.create("https://github.com/xx/xx/132312")))).build();
//        modelRouter.getChatClient(model).prompt().user(question);
//        modelRouter.getChatClient(model).prompt().messages(question);

        // wait decision key list（common is tool call id）
        List<String> options = ToolCallDecisions.awaitingDecision(chatResponse);

        return new ChatResult.Answer(sessionID, responseSpec.content());
    }

    public String deepChat(String sessionID, String model, String message) {
        return modelRouter.getChatClient(model).prompt()
                .user(message)
                .advisors(SessionAdvisors.session(sessionID))
                .call()
                .content();
    }

    public ChatResult handle(String sessionID, String model, String userPrompt, WorkSpace workSpace) {
        var chatClient = modelRouter.getChatClient(model);
        Set<String> available = toolService.availableToolNames(new ToolContext(sessionID, null, null));
        List<ToolCallback> initialTools = toolService.resolve(available);

        ChatResponse reply = chatClient.prompt()
                .user(userPrompt)
                .user(workSpace.path())
                .advisors(SessionAdvisors.session(sessionID))
                .options(ToolCallingChatOptions.builder().toolCallbacks(initialTools))
                .call().chatResponse();

        List<String> awaiting = ToolCallDecisions.awaitingDecision(reply);

        // just Q&A
        if (awaiting.isEmpty()) {
            return new ChatResult.Answer(sessionID, reply.getResult().getOutput().getText());
        }

        // call PendingApproval
        List<String> allKeys = ToolCallDecisions.toolCallKeys(reply.getResult().getOutput());
        List<ChatResult.PendingCall> pendingCalls = allKeys.stream()
                .map(key -> {
                    var call = reply.getResult().getOutput().getToolCalls().stream()
                            .filter(c -> c.id().equals(key)).findFirst().orElseThrow();
                    return new ChatResult.PendingCall(key, call.name(), call.arguments(),
                            awaiting.contains(key));
                }).toList();

        String pauseId = UUID.randomUUID().toString();

        pauseStore.save(new PausedState(pauseId, sessionID, model, reply, allKeys));

        return new ChatResult.PendingApproval(sessionID, pauseId, pendingCalls);
    }

    public ChatResult resume(String sessionID, String model, String pauseId,
                             Map<String, Boolean> userDecisions) {
        PausedState paused = pauseStore.load(pauseId, sessionID).orElse(null);

        if (paused == null) {
            return new ChatResult.Answer(sessionID, "About pauseId = " + pauseId + " the resume is error, Place check it!");
        }

        var chatClient = modelRouter.getChatClient(model);

        List<ToolCallDecision> decisions = new ArrayList<>();
        for (String key : paused.allKeys()) {
            if (Boolean.TRUE.equals(userDecisions.get(key))) {
                decisions.add(ToolCallDecision.allow(key));
            } else {
                decisions.add(ToolCallDecision.deny(key, "User denied the operation."));
            }
        }
        Set<String> requestedNames = paused.reply().getResult().getOutput()
                .getToolCalls().stream().map(AssistantMessage.ToolCall::name)
                .collect(Collectors.toSet());
        List<ToolCallback> neededTools = toolService.resolve(requestedNames);

        Prompt toolPrompt = new Prompt(List.of(),
                ToolCallingChatOptions.builder().toolCallbacks(neededTools).build());

        ToolExecutionResult result = toolCallingManager.executeToolCalls(
                toolPrompt, paused.reply(),
                ToolCallDecisions.of(decisions.toArray(new ToolCallDecision[0])));

        List<Message> newMessages = result.conversationHistory()
                .subList(result.conversationHistory().size() - 1,
                        result.conversationHistory().size());

        ChatResponse finalResponse = chatClient.prompt()
                .messages(newMessages)
                .advisors(SessionAdvisors.session(sessionID))
                .call().chatResponse();

        pauseStore.remove(pauseId);

        List<String> newAwaiting = ToolCallDecisions.awaitingDecision(finalResponse);
        // has new pause option?
        if (!newAwaiting.isEmpty()) {
            String newPauseId = UUID.randomUUID().toString();

            pauseStore.save(new PausedState(pauseId, sessionID, model, finalResponse, ToolCallDecisions.toolCallKeys(finalResponse.getResult().getOutput())));

            // return new pending approval
            return new ChatResult.PendingApproval(sessionID, newPauseId, buildPendingCalls(finalResponse, newAwaiting));
        }

        return new ChatResult.Answer(sessionID, finalResponse.getResult().getOutput().getText());
    }

    private List<ChatResult.PendingCall> buildPendingCalls(ChatResponse response, List<String> awaiting) {
        AssistantMessage output = response.getResult().getOutput();
        List<AssistantMessage.ToolCall> toolCalls = output.getToolCalls();
        List<String> allKeys = ToolCallDecisions.toolCallKeys(output);

        List<ChatResult.PendingCall> result = new ArrayList<>(toolCalls.size());
        for (int i = 0; i < toolCalls.size(); i++) {
            String key = i < allKeys.size() ? allKeys.get(i) : "#" + i;
            AssistantMessage.ToolCall call = toolCalls.get(i);
            result.add(new ChatResult.PendingCall(
                    key,
                    call.name(),
                    call.arguments(),
                    awaiting.contains(key)
            ));
        }
        return result;
    }
}