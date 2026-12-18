import java.io.*;
import java.net.*;
import java.util.*;

public class IndovinaServer {

    public static final String MSG_INDOVINATO = "0";
    public static final String MSG_MAGGIORE = "1";
    public static final String MSG_MINORE = "2";
    public static final String MSG_ERRORE = "3";
    public static final String MSG_NOME_OK = "4";
    public static final String MSG_NOME_OCCUPATO = "5";
    public static final int PORTA = 3737;

    private static List<Giocatore> giocatori = new ArrayList<>();
    private static int numeroSegreto;

    static class Giocatore {
        public BufferedReader in;
        public DataOutputStream out;
        public String nome;

        public Giocatore(Socket socket, String nome) throws IOException {
            this.in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            this.out = new DataOutputStream(socket.getOutputStream());
            this.nome = nome;
        }
    }

    public static void main(String[] args) throws IOException {
        numeroSegreto = numeroCasuale();
        ServerSocket welcomeSocket = new ServerSocket(PORTA);
        System.out.println("Server avviato. Numero segreto: " + numeroSegreto);

        while (true) {
            System.out.println("In attesa di un client...");
            Socket connectionSocket = welcomeSocket.accept();

            Thread clientThread = new Thread(() -> {
                Giocatore giocatore = null;
                try {
                    giocatore = registraGiocatore(connectionSocket);

                    if (giocatore != null) {
                        gioca(giocatore);
                    }
                } catch (IOException e) {
                    System.out.println("Connessione persa con " + (giocatore != null ? giocatore.nome : "un client"));
                } finally {
                    if (giocatore != null) {
                        synchronized (giocatori) {
                            giocatori.remove(giocatore);
                        }
                        System.out.println(giocatore.nome + " si è disconnesso.");
                    }
                    try {
                        connectionSocket.close();
                    } catch (IOException e) {
                        // socket già chiuso
                    }
                }
            });

            clientThread.start();
        }
    }

    private static Giocatore registraGiocatore(Socket socket) throws IOException {
        BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        DataOutputStream out = new DataOutputStream(socket.getOutputStream());

        while (true) {
            String propostaNome = in.readLine();
            if (propostaNome == null) {
                return null;
            }
            propostaNome = propostaNome.trim();

            Giocatore nuovoGiocatore = null;
            synchronized (giocatori) {
                boolean nomeOccupato = propostaNome.isEmpty();
                for (Giocatore g : giocatori) {
                    if (g.nome.equals(propostaNome)) {
                        nomeOccupato = true;
                        break;
                    }
                }
                if (!nomeOccupato) {
                    nuovoGiocatore = new Giocatore(socket, propostaNome);
                    giocatori.add(nuovoGiocatore);
                }
            }

            if (nuovoGiocatore != null) {
                nuovoGiocatore.out.writeBytes(MSG_NOME_OK + "\n");
                System.out.println(nuovoGiocatore.nome + " si è connesso.");
                return nuovoGiocatore;
            } else {
                out.writeBytes(MSG_NOME_OCCUPATO + "\n");
            }
        }
    }

    private static void gioca(Giocatore giocatore) throws IOException {
        while (true) {
            String linea = giocatore.in.readLine();
            if (linea == null) {
                break;
            }

            try {
                int tentativo = Integer.parseInt(linea);

                if (tentativo > numeroSegreto) {
                    giocatore.out.writeBytes(MSG_MINORE + "\n");
                } else if (tentativo < numeroSegreto) {
                    giocatore.out.writeBytes(MSG_MAGGIORE + "\n");
                } else {
                    synchronized (giocatori) {
                        for (Giocatore g : giocatori) {
                            try {
                                g.out.writeBytes(MSG_INDOVINATO + "\n");
                                g.out.writeBytes(giocatore.nome + "\n");
                            } catch (IOException e) {
                                // ignora i client che si sono disconnessi
                            }
                        }
                    }
                    numeroSegreto = numeroCasuale();
                    break;
                }
            } catch (NumberFormatException e) {
                giocatore.out.writeBytes(MSG_ERRORE + "\n");
            }
        }
    }

    public static int numeroCasuale() {
        return (int) (Math.random() * 1000) + 1;
    }
}
