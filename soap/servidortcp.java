import java.io.*;
import java.net.*;
import java.util.*;

public class ServidorTCP {

    static final int PUERTO = 5002;
    static final String MYSQL_EXE = "C:\\xampp\\mysql\\bin\\mysql.exe";
    static final String DB_NAME = "biblioteca_db";
    static final String DB_USER = "root";
    static final String DB_PASS = ""; 

    public static void main(String[] args) {
        try (ServerSocket server = new ServerSocket(PUERTO)) {
            System.out.println("Servidor TCP escuchando en el puerto " + PUERTO);
            while (true) {
                Socket client = server.accept();
                new Thread(() -> atender(client)).start();
            }
        } catch (IOException e) {
            System.out.println("Error en el servidor: " + e.getMessage());
        }
    }

    static void atender(Socket client) {
        try (client;
             BufferedReader fromClient = new BufferedReader(new InputStreamReader(client.getInputStream()));
             PrintStream toClient = new PrintStream(client.getOutputStream())) {

            String recibido = fromClient.readLine();
            System.out.println("Llego: " + recibido);
            String respuesta = procesarSolicitud(recibido);
            toClient.println(respuesta);
            System.out.println("Respondi: " + respuesta);

        } catch (Exception e) {
            System.out.println("Error con un cliente: " + e.getMessage());
        }
    }
    static String procesarSolicitud(String mensaje) {
        if (mensaje == null || mensaje.trim().isEmpty()) {
            return "ALERTA|mensaje vacio";
        }

        String[] partes = mensaje.split("\\|");
        if (partes.length != 3 || !partes[0].trim().equalsIgnoreCase("SALIDA")) {
            return "ALERTA|formato invalido";
        }

        String codigoEjemplar = partes[1].trim().replaceAll("[^a-zA-Z0-9_-]", "");
        String ru = partes[2].trim().replaceAll("[^a-zA-Z0-9_-]", "");

        try {
            String sqlConsulta = "SELECT ru FROM prestamos WHERE codigo_ejemplar = '" + codigoEjemplar + "' AND estado = 'prestado' LIMIT 1;";
            String ruPrestamo = ejecutarSQL(sqlConsulta).trim();

            String resultado;
            String motivo;

            if (!ruPrestamo.isEmpty()) {
                if (ruPrestamo.equals(ru)) {
                    resultado = "PERMITIDO";
                    motivo = "Prestamo activo valido";
                } else {
                    resultado = "ALERTA";
                    motivo = "Ejemplar prestado a otro estudiante";
                }
            } else {
                resultado = "ALERTA";
                motivo = "Ejemplar no prestado";
            }
            String sqlInsert = "INSERT INTO registro_salidas (codigo_ejemplar, ru, resultado, motivo, fecha_hora) "
                    + "VALUES ('" + codigoEjemplar + "', '" + ru + "', '" + resultado + "', '" + motivo + "', NOW());";
            ejecutarSQL(sqlInsert);

            return resultado.equals("PERMITIDO") ? "PERMITIDO" : "ALERTA|" + motivo;

        } catch (Exception e) {
            System.out.println("Error MySQL: " + e.getMessage());
            return "ALERTA|Error en base de datos";
        }
    }

    static String ejecutarSQL(String sql) throws IOException, InterruptedException {
        List<String> cmd = new ArrayList<>();
        cmd.add(MYSQL_EXE);
        cmd.add("-u");
        cmd.add(DB_USER);
        if (!DB_PASS.isEmpty()) {
            cmd.add("-p" + DB_PASS);
        }
        cmd.add("-D");
        cmd.add(DB_NAME);
        cmd.add("-N"); 
        cmd.add("-B"); 
        cmd.add("-e");
        cmd.add(sql);

        ProcessBuilder pb = new ProcessBuilder(cmd);
        pb.redirectErrorStream(true);
        Process p = pb.start();

        StringBuilder salida = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
            String linea;
            while ((linea = br.readLine()) != null) {
                salida.append(linea).append("\n");
            }
        }
        int exitCode = p.waitFor();
        if (exitCode != 0) {
            throw new IOException("MySQL fallo: " + salida);
        }
        return salida.toString();
    }
}