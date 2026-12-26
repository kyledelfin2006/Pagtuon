package com.pagtuon.content.domain;

public record Message(String from, String role, String text, Channel channel) {

    public Message {
        channel = channel == null ? Channel.GROUP : channel;
    }
}
