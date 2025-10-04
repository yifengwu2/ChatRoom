package com.rain.y;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;

public class ChatServer {
    private final int port;
    private final List<ClientHandler> clients;
    private ServerSocket serverSocket;

    public ChatServer(int port) {
        this.port = port;
        this.clients = new ArrayList<>();
    }

    //启动服务器
    public void start(){
        try {
            serverSocket = new ServerSocket(port);
            System.out.println("聊天服务器启动成功，端口" + port);
            while (true) {
                Socket clientSocket = serverSocket.accept();
                // 这里需要获取客户端发来的昵称（稍后我们处理）
                String nickname = "用户" + clients.size();
                ClientHandler handler = new ClientHandler(clientSocket, nickname);
                new Thread(handler).start();
            }
        }catch (IOException e){
            System.err.println("服务器启动失败：" + e.getMessage());
            e.printStackTrace();
        }
    }

    //广播
    private void broadcast(ChatMessage msg) {
        List<ClientHandler> validClient = new ArrayList<>(clients);
        for (ClientHandler client : validClient) {
            if (client.out != null) {//防止空指针
                try {
                    client.out.writeObject(msg);
                    client.out.flush();//立即发送
                } catch (IOException e) {
                    System.out.println("向" + client.nickname + "发送失败");
                    clients.remove(client);
                    try {
                        client.socket.close();
                    } catch (IOException ex) {
                        e.printStackTrace();
                    }
                }
            }
        }
    }

    // 定义一个内部类来处理每个客户端
    private class ClientHandler implements Runnable {
        private Socket socket;
        private ObjectInputStream in;
        private ObjectOutputStream out;
        private String nickname;

        public ClientHandler(Socket socket, String nickname) {
            this.socket = socket;
            this.nickname = nickname;
            try {
                //先创建ObjectOutputStream(必须先创建，否则会阻塞)
                out = new ObjectOutputStream(socket.getOutputStream());
                out.flush();

                //在创建ObjectInputStream
                in = new ObjectInputStream(socket.getInputStream());

                this.nickname = nickname;
            } catch (IOException e) {
                System.out.println("客户端初始化失败：" + e.getMessage());
                e.printStackTrace();
                try {
                    socket.close();
                } catch (IOException ex) {
                    e.printStackTrace();
                }
            }
        }

        @Override
        public void run() {
            try {
                // 先读取客户端发送的昵称
                Object obj = in.readObject();
                if (obj instanceof String name) {
                    this.nickname = name;
                } else {
                    System.out.println("非法昵称格式");
                    return;
                }
            }catch (Exception e){
                e.printStackTrace();
            }

            clients.add(this);
            broadcast(new ChatMessage(ChatMessage.TYPE_SYSTEM, "[系统]", "欢迎" + nickname + "加入聊天室"));

            try {
                //主循环
                Object receive;
                while ((receive = in.readObject()) != null) {
                    if (receive instanceof ChatMessage message) {
                        System.out.println("收到" + message.getSender() + "的消息");
                        broadcast(message);
                    }
                }

            } catch (IOException | ClassNotFoundException e) {
                System.out.println(nickname + "断开连接" + e.getMessage());
            } finally {
                clients.remove(this);
                broadcast(new ChatMessage(ChatMessage.TYPE_SYSTEM, "[系统]", nickname + "离开了聊天室"));
                try {
                    socket.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }
    }

    //主方法
    public static void main(String[] args) {
        ChatServer server = new ChatServer(8888);
            server.start();

    }
}
