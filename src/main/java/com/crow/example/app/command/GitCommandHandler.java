package com.crow.example.app.command;

import com.crow.example.common.decorator.CommandHandler;
import org.springframework.stereotype.Component;

@Component
public class GitCommandHandler extends CommandHandler<GItCommand> {

    @Override
    public void handle(GItCommand cmd) {

    }
}
