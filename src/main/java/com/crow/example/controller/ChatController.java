package com.crow.example.controller;

import com.crow.example.common.decorator.ChatRequest;
import com.crow.example.common.decorator.ChatResult;
import com.crow.example.domain.chat.service.AgentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/chat")
@RequiredArgsConstructor
public class ChatController {

    // new chat return a cID
    public final AgentService agentService;

    /**
     * new a chat
     * Before Open a chat, first call /new to create a cid(ConversationID) used in a Multi-turn and continuous conversations
     * @return chat ID
     */
    @GetMapping("/new")
    public String NewChat() {
        // TODO: create a about new chat-context window
        return openChat();
    }


    @PostMapping("/fast/{cID}")
    public ChatResult fastChat(@PathVariable String cID, @RequestBody ChatRequest prompt) {  // need return a schema the result
        // if cid = nil to open a chat
        if (cID.isEmpty()) {
            cID = openChat();
        }
        return agentService.fastChat(cID, prompt.model(), prompt.userPrompt());
    }

    /**
     * chat loop by cID
     * @param cID    current chat the id
     * @param prompt    user send message prompt
     * @return Result Object
     * result e.g.: {
     *     "status": "1",   // 0: done  1: Awaiting Confirm  2: fail
     *     "detail": "What was thought, what was done, how it was done, and what the outcome was",
     *     "spent": 134331211   // token unit
     *     ...
     * }
     */
    @PostMapping("/{cID}")
    public ChatResult Chat(@RequestBody ChatRequest prompt, @PathVariable String cID) {  // need return a schema the result
        // moke message
//        prompt = """
//                Login Modification Plan:
//                1. Introduce `SmsCodeAuthenticationToken` to carry the mobile number and verification code.
//                2. Introduce `SmsCodeAuthenticationProvider` to validate the verification code and load the user.
//                3. Register the provider with the `AuthenticationManager`.
//                4. Add a `/login/sms` endpoint to accept the mobile number and verification code.
//                5. Keep the existing `UsernamePasswordAuthenticationFilter` logic unchanged.
//
//                核心代码：
//                class SmsCodeAuthenticationProvider implements AuthenticationProvider {
//                    public Authentication authenticate(Authentication auth) {
//                        String mobile = (String) auth.getPrincipal();
//                        String code   = (String) auth.getCredentials();
//                        if (!smsCodeService.validate(mobile, code)) {
//                            throw new BadCredentialsException("验证码错误或已过期");
//                        }
//                        UserDetails user = userDetailsService.loadUserByUsername(mobile);
//                        return new SmsCodeAuthenticationToken(user, user.getAuthorities());
//                    }
//                }
//                """;

        // TODO: here call agentService to handler user-request by cID, and return result or Awaiting confirmation operation

        // if cid = nil to open a chat
        if (cID.isEmpty()) {
            cID = openChat();
        }

        return agentService.handle(cID, prompt.model(), prompt.userPrompt());
    }

    @PostMapping(path = "/stream/{cID}", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public ChatResponse stream(@PathVariable String cID, @RequestBody ChatRequest prompt) {

        return null;
    }

    /**
     * new a agent work-flow
     * @param flow
     * @return
     */
    @PostMapping("/new/work-flow")
    public boolean NewWorkFlow(@RequestParam Object flow) {
        // TODO
        return true;
    }
    
    private String openChat() {
        return UUID.randomUUID().toString();
    }

}
