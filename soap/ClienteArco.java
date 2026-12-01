import java.io.*;
import java.net.Socket;
import java.util.Scanner;

public class ClienteArco {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        while (true) {
            System.out.print("Codigo de Ejemplar (o 'salir'): ");
            String codigo = sc.nextLine().trim();
            if (codigo.equalsIgnoreCase("salir")) break;

            System.out.print("RU del Estudiante: ");
            String ru = sc.nextLine().trim();

            try (Socket socket = new Socket("localhost", 5002);
                 PrintStream toServer = new PrintStream(socket.getOutputStream());
                 BufferedReader fromServer = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

                String trama = "SALIDA|" + codigo + "|" + ru;
                toServer.println(trama);

                String respuesta = fromServer.readLine();
                System.out.println("Central responde: " + respuesta);
            } catch (IOException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }
}