package com.crow.example.common.decorator;

public abstract class CommandHandler<C> {

    public abstract void handle(C cmd);
}
