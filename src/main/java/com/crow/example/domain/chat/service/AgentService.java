package com.crow.example.domain.chat.service;

import com.crow.example.common.decorator.ChatResult;
import com.crow.example.common.decorator.MultiProviderModelRouter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.*;
import org.springframework.ai.session.SessionService;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AgentService {

    private final ToolCallingManager toolCallingManager;
    private final GitToolService gitTools;
    private final SessionService sessionService;
    private final MultiProviderModelRouter modelRouter;

    public ChatResult fastChat(String sID, String model, String message) {

        ChatClient.CallResponseSpec responseSpec = modelRouter.getChatClient(model).prompt()
                // NOTE: store a conversation need save by sessionService
                .advisors(SessionAdvisors.session(sID))
                .user(message)
                .call();
        if (responseSpec == null) {
            return ChatResult.nothing();
        }
        ChatResponse chatResponse = responseSpec.chatResponse();

        // mock a question and url in user message
//        UserMessage question = UserMessage.builder().part(TextPart.of("请检查这个PR有什么问题")).part(MediaPart.of(new Media(MediaType.TEXT_HTML, URI.create("https://github.com/xx/xx/132312")))).build();
//        modelRouter.getChatClient(model).prompt().user(question);
//        modelRouter.getChatClient(model).prompt().messages(question);

        // wait decision key list（common is tool call id）
        List<String> options = ToolCallDecisions.awaitingDecision(chatResponse);

        return ChatResult.answer(sID, responseSpec.content(), ToolCallDecisions.isAwaitingDecision(chatResponse), options);
    }

    public String deepChat(String sID, String model, String message) {
        return modelRouter.getChatClient(model).prompt()
                .user(message)
                .advisors(SessionAdvisors.session(sID))
                .call()
                .content();
    }

    public ChatResult handle(String sID, String model, String userPrompt) {
        var chatClient = modelRouter.getChatClient(model);
        ChatResponse reply = chatClient.prompt()
                .user(userPrompt)
                // create a conversation id and send to LLM
                .advisors(SessionAdvisors.session(sID))
                .call()
                .chatResponse();

        List<String> awaiting = ToolCallDecisions.awaitingDecision(reply);
        if (awaiting.isEmpty()) {
            log.debug(reply.getResult().getOutput().getText());
            return ChatResult.nothing();
        }

        // Show pending git operations and ask for permission
        log.debug("=== Git operations awaiting confirmation ===");
        for (AssistantMessage.ToolCall call : reply.getResult().getOutput().getToolCalls()) {
            if (awaiting.contains(call.id())) {
                log.debug("Tool: {}, args: {}", call.name(), call.arguments());
            }
        }

        boolean allowed = askUserPermission();

        ToolCallDecisions decisions = allowed
                ? ToolCallDecisions.of(ToolCallDecision.allow(awaiting.get(0)))
                : ToolCallDecisions.of(ToolCallDecision.deny(awaiting.get(0), "User denied the git operation."));

        Prompt originalPrompt = new Prompt(
                List.of(),
                ToolCallingChatOptions.builder()
                        .toolCallbacks(ToolCallbacks.from(gitTools))
                        .build());

        ToolExecutionResult result =
                toolCallingManager.executeToolCalls(originalPrompt, reply, decisions);

        ChatClient.CallResponseSpec responseSpec = chatClient.prompt()
                .messages(result.conversationHistory())
                .call();

        ChatResponse chatResponse = responseSpec.chatResponse();

        String finalAnswer = responseSpec.content();

        log.debug("Final answer:\n {}", finalAnswer);

        List<String> options = ToolCallDecisions.awaitingDecision(chatResponse);

        return ChatResult.answer(sID, finalAnswer, ToolCallDecisions.isAwaitingDecision(chatResponse), options);
    }

    private boolean askUserPermission() {
        System.out.print("Allow this git operation? (yes/no): ");
        return "yes".equalsIgnoreCase(new java.util.Scanner(System.in).nextLine().trim());
    }
}