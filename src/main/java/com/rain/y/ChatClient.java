package com.rain.y;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

/**
 * 支持发送对象的图形化客户端
 */
public class ChatClient extends JFrame {
    private JTextField nicknameField;
    private JTextField messageField;
    private JButton connectButton;
    private JButton sendButton;
    private JTextArea chatArea;

    private ObjectOutputStream out; //用于发送对象
    private ObjectInputStream in; //用于接收消息
    private Socket socket;

    public ChatClient() {
        initializeUI();
    }

    private void initializeUI() {
        //标题
        setTitle("聊天客户端");
        //关闭别直接退出（要我们自己处理）
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                //自定义关闭逻辑，先断开，再退出
                disconnect();
                System.exit(0);
            }
        });
        //设置大小
        setSize(500, 400);
        //窗口居中
        setLocationRelativeTo(null);

        //顶部面板：昵称+按钮
        JPanel topPanel = new JPanel(new FlowLayout());
        topPanel.add(new JLabel("昵称:"));
        nicknameField = new JTextField(10);
        connectButton = new JButton("连接");
        topPanel.add(nicknameField);
        topPanel.add(connectButton);

        //中间面板：聊天区域
        chatArea = new JTextArea();
        chatArea.setEditable(false);
        JScrollPane scrollPane = new JScrollPane(chatArea);

        //底部面板：消息输入区
        JPanel bottomPanel = new JPanel(new BorderLayout());
        messageField = new JTextField();
        sendButton = new JButton("发送");
        sendButton.setEnabled(false);
        bottomPanel.add(messageField, BorderLayout.CENTER);
        bottomPanel.add(sendButton, BorderLayout.EAST);

        //整体布局--把三块拼起来
        setLayout(new BorderLayout());
        add(topPanel, BorderLayout.NORTH);
        add(chatArea, BorderLayout.CENTER);
        add(bottomPanel, BorderLayout.SOUTH);

        //事件:连接按钮
        connectButton.addActionListener((ActionEvent e) -> connectToServer());
        //事件：发送按钮
        sendButton.addActionListener((ActionEvent e) -> sendMessage());
        //回车按钮
        messageField.addActionListener((ActionEvent e) -> sendMessage());

    }

    //连接服务器
    private void connectToServer() {
        String nickname = nicknameField.getText().trim();
        if (nickname.isEmpty()) {
            JOptionPane.showMessageDialog(this, "请输入昵称！");
            return;
        }
        try {
             socket = new Socket("localhost", 8888);
            // 注意：必须先写 ObjectOutputStream，再读 ObjectInputStream
            out = new ObjectOutputStream(socket.getOutputStream());
            out.flush();
            in = new ObjectInputStream(socket.getInputStream());

            //第一步：先发送纯字符串昵称（给服务器用）
            out.writeObject(nickname); //先发 String
            out.flush();

            //发送登陆消息（对象）
            ChatMessage loginMsg = new ChatMessage(
                    ChatMessage.TYPE_SYSTEM,
                    nickname,
                    "上线了"
            );
            out.writeObject(loginMsg);
            out.flush();

            chatArea.append("已连接到服务器\n");
            connectButton.setEnabled(false);
            nicknameField.setEnabled(false);
            sendButton.setEnabled(true);
            messageField.requestFocus();

            //开启接收线程
            startReceiveThread();

        } catch (IOException e) {
            chatArea.append("连接失败：" + e.getMessage() + "\n");
        }
    }

    //发送消息
    private void sendMessage() {
        String content = messageField.getText().trim();
        if (content.isEmpty()) return;

        String nickname = nicknameField.getText();

        try {
            ChatMessage msg;
            if (content.startsWith("/")) {
                //命令消息
                msg = new ChatMessage(ChatMessage.TYPE_COMMAND, nickname, content);
            } else {
                //普通聊天
                msg = new ChatMessage(ChatMessage.TYPE_CHAT, nickname, content);
            }
            out.writeObject(msg);

        } catch (IOException e) {
            chatArea.append("发送失败" + e.getMessage() + "\n");
        }

    }

    //开启线程接收服务器消息
    private void startReceiveThread() {
        new Thread(() -> {
            try {
                Object obj;
                while ((obj = in.readObject()) != null) {
                    if (obj instanceof ChatMessage msg){
                        String display = fomatMessage(msg);
                        SwingUtilities.invokeLater(() -> chatArea.append(display + "\n"));
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
                SwingUtilities.invokeLater(
                        () -> {
                            chatArea.append("连接已断开\n");
                            disconnect();
                        });
            }
        }).start();
    }

    private String fomatMessage(ChatMessage message) {
        String sender = message.getSender();
        String content = message.getContent();
        String type = message.getType();

        return switch (type) {
            case ChatMessage.TYPE_SYSTEM -> "【系统】 " + content;
            case ChatMessage.TYPE_CHAT -> sender + ": "+content;
            case ChatMessage.TYPE_COMMAND -> "【命令】 " + sender + " " + content;
            default -> sender + ": " + content;
        };
    }
    //断开连接
    private void disconnect() {
        try {
            if (out != null) out.close();
        } catch (IOException e) {
        }
        try {
            if (in != null) in.close();
        } catch (IOException e) {
        }
        try {
            if (socket != null && !socket.isClosed()) {
                socket.close(); // 关闭 socket
            }
        }catch (Exception e){

        }
        sendButton.setEnabled(false);
        connectButton.setEnabled(true);
        nicknameField.setEnabled(true);

    }

    public static void main(String[] args) {
        //启动客户端
        SwingUtilities.invokeLater(()-> new ChatClient().setVisible(true));
    }


}
