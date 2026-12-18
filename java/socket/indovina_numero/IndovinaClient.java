import java.io.*;
import java.net.*;

public class IndovinaClient {

    private static BufferedReader inFromUser;
    private static BufferedReader inFromServer;
    private static DataOutputStream outToServer;

    public static void main(String[] args) throws IOException {
        Socket clientSocket = new Socket("localhost", IndovinaServer.PORTA);
        inFromUser = new BufferedReader(new InputStreamReader(System.in));
        inFromServer = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
        outToServer = new DataOutputStream(clientSocket.getOutputStream());

        String nome = scegliNome();

        if (nome != null) {
            gestisciInvioTentativi();
            ascoltaServer(nome);
        }

        clientSocket.close();
    }

    // chiede all'utente il nickname finché il server non lo accetta
    private static String scegliNome() throws IOException {
        while (true) {
            System.out.println("Come ti chiami?");
            String nome = inFromUser.readLine();
            outToServer.writeBytes(nome + "\n");

            String risposta = inFromServer.readLine();
            if (risposta == null) {
                System.out.println("Connessione chiusa dal server.");
                return null;
            }

            if (risposta.equals(IndovinaServer.MSG_NOME_OK)) {
                System.out.println("Benvenuto " + nome + "! Prova a indovinare il numero (1-1000):");
                return nome;
            }

            if (risposta.equals(IndovinaServer.MSG_NOME_OCCUPATO)) {
                System.out.println("Nickname già in uso o non valido, riprova.");
            }
        }
    }

    private static void gestisciInvioTentativi() {
        Thread t = new Thread(() -> {
            try {
                while (true) {
                    String tentativo = inFromUser.readLine();
                    if (tentativo == null) {
                        break;
                    }
                    outToServer.writeBytes(tentativo + "\n");
                }
            } catch (IOException e) {
                // il socket è stato chiuso dal server
            }
        });
        t.setDaemon(true);
        t.start();
    }

    private static void ascoltaServer(String nome) throws IOException {
        while (true) {
            String msg = inFromServer.readLine();
            if (msg == null) {
                System.out.println("Connessione chiusa dal server.");
                return;
            }

            if (msg.equals(IndovinaServer.MSG_MINORE)) {
                System.out.println("Il numero segreto è più basso!");
            } else if (msg.equals(IndovinaServer.MSG_MAGGIORE)) {
                System.out.println("Il numero segreto è più alto!");
            } else if (msg.equals(IndovinaServer.MSG_ERRORE)) {
                System.out.println("Inserisci un numero intero valido!");
            } else if (msg.equals(IndovinaServer.MSG_INDOVINATO)) {
                String nomeVincitore = inFromServer.readLine();
                if (nome.equals(nomeVincitore)) {
                    System.out.println("Numero segreto trovato!");
                } else {
                    System.out.println("Ha vinto " + nomeVincitore);
                }
                return;
            }
        }
    }
}

