package com.rain.y;

import java.io.Serializable;

/**
 * 这是一个"消息"对象，用来在网络上传输结构化数据
 */
public class ChatMessage implements Serializable {
    private static final long serialVersionUID=1L;

    //消息类型的常量
    public static final String TYPE_CHAT="CHAT"; //普通聊天
    public static final String TYPE_PRIVATE="PRIVATE";//私聊
    public static final String TYPE_COMMAND="COMMAND";//命令，如/users
    public static final String TYPE_SYSTEM="SYSTEM";//系统消息

    //成员变量
    private String type;
    private String sender;
    private String content;

    // 构造函数：创建消息时必须指定类型、发送者、内容
    public ChatMessage(String type, String sender, String content) {
        this.type = type;
        this.sender = sender;
        this.content = content;
    }

    public String getType() {
        return type;
    }

    public String getSender() {
        return sender;
    }

    public String getContent() {
        return content;
    }

    public void setType(String type) {
        this.type = type;
    }

    public void setSender(String sender) {
        this.sender = sender;
    }

    public void setContent(String content) {
        this.content = content;
    }

    @Override
    public String toString() {
        return "ChatMessage{" +
                "type='" + type + '\'' +
                ", sender='" + sender + '\'' +
                ", content='" + content + '\'' +
                '}';
    }
}
