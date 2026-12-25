package com.pagtuon.content;

public record Message(String from, String role, String text, Channel channel) {

    public Message {
        channel = channel == null ? Channel.GROUP : channel;
    }
}
