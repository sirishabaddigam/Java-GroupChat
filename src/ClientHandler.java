import java.io.*;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ClientHandler implements Runnable {

    // Synchronized list to store all clients
    public static List<ClientHandler> clientHandlers = Collections.synchronizedList(new ArrayList<>());
    private Socket socket;
    private BufferedReader bufferedReader;
    private BufferedWriter bufferedWriter;
    private String clientUsername;

    public ClientHandler(Socket socket) {
        try {
            this.socket = socket;
            this.bufferedWriter = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream()));
            this.bufferedReader = new BufferedReader(new InputStreamReader(socket.getInputStream()));

            // Read username from client
            this.clientUsername = bufferedReader.readLine();

            // Send existing clients to new client
            synchronized (clientHandlers) {
                for (ClientHandler client : clientHandlers) {
                    bufferedWriter.flush();
                }
            }

            // Add this client to the list
            clientHandlers.add(this);

            // Notify existing clients (not the new one) that someone joined
            broadcastMessage("SERVER: " + clientUsername + " has entered the chat!", false);

        } catch (IOException e) {
            closeEverything();
        }
    }

    @Override
    public void run() {
        String messageFromClient;

        while (socket.isConnected()) {
            try {
                messageFromClient = bufferedReader.readLine();
                if (messageFromClient != null) {
                    // Send normal messages to all except sender
                    broadcastMessage(clientUsername + ": " + messageFromClient, false);
                }
            } catch (IOException e) {
                closeEverything();
                break;
            }
        }
    }

    // Broadcast messages to clients
    public void broadcastMessage(String message, boolean includeSender) {
        synchronized (clientHandlers) {
            for (ClientHandler client : clientHandlers) {
                try {
                    if (includeSender || !client.clientUsername.equals(this.clientUsername)) {
                        client.bufferedWriter.write(message);
                        client.bufferedWriter.newLine();
                        client.bufferedWriter.flush();
                    }
                } catch (IOException e) {
                    client.closeEverything();
                }
            }
        }
    }

    // Remove client
    public void removeClientHandler() {
        clientHandlers.remove(this);
        broadcastMessage("SERVER: " + clientUsername + " has left the chat!", false);
    }

    // Close all resources
    public void closeEverything() {
        removeClientHandler();
        try {
            if (bufferedReader != null) bufferedReader.close();
            if (bufferedWriter != null) bufferedWriter.close();
            if (socket != null) socket.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
