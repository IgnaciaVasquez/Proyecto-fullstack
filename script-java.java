import java.io.*;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class RegistroEntrenamiento {
    private static final String ARCHIVO_TEMP = "progreso_actual.dat";
    private static final String ARCHIVO_FINAL = "progreso_entrenamiento.txt";
    private static final String[] CATEGORIAS = {"Multishot", "Tracking", "Cognicion", "Timming"};
    private static final Scanner sc = new Scanner(System.in);

    public static void main(String[] args) {
        Map<String, Object> estado = cargarRespaldo();

        List<Map<String, Double>> normales = (List<Map<String, Double>>) estado.get("normales");
        List<Double> bots = (List<Double>) estado.get("bots");
        int fase = (int) estado.get("fase");

        if (!normales.isEmpty() || !bots.isEmpty()) {
            System.out.print("Se encontro una sesion sin terminar. Continuar? (s/n): ");
            if (!sc.nextLine().equalsIgnoreCase("s")) {
                normales.clear();
                bots.clear();
                fase = 1;
            }
        }

        // Fase 1: Ejercicios
        if (fase == 1) {
            while (normales.size() < 6) {
                System.out.println("\n--- Ejercicios: Intento " + (normales.size() + 1) + " de 6 ---");
                Map<String, Double> intento = new HashMap<>();
                for (String cat : CATEGORIAS) {
                    System.out.print("Ingrese " + cat + ": ");
                    try {
                        intento.put(cat, Double.parseDouble(sc.nextLine()));
                    } catch (NumberFormatException e) {
                        intento.put(cat, 0.0);
                    }
                }
                normales.add(intento);
                guardarRespaldo(normales, bots, 1);
            }
            fase = 2;
            guardarRespaldo(normales, bots, 2);
        }

        // Fase 2: Bots
        if (fase == 2) {
            System.out.println("\n******************************");
            System.out.println("FASE DE 100 BOTS");
            System.out.println("******************************");
            while (bots.size() < 3) {
                System.out.print("100 Bots - Intento " + (bots.size() + 1) + " de 3: ");
                try {
                    bots.add(Double.parseDouble(sc.nextLine()));
                } catch (NumberFormatException e) {
                    bots.add(0.0);
                }
                guardarRespaldo(normales, bots, 2);
            }
        }

        finalizarSesion(normales, bots);
        System.out.println("\nPresiona ENTER para salir...");
        sc.nextLine();
    }

    private static void finalizarSesion(List<Map<String, Double>> normales, List<Double> bots) {
        String fecha = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        
        try (PrintWriter writer = new PrintWriter(new FileWriter(ARCHIVO_FINAL, true))) {
            writer.println("\n" + "=".repeat(50));
            writer.println("SESION: " + fecha);
            writer.println("=".repeat(50));

            for (String cat : CATEGORIAS) {
                List<String> puntajes = new ArrayList<>();
                double mejor = -1.0;
                for (Map<String, Double> intento : normales) {
                    double v = intento.get(cat);
                    puntajes.add(String.valueOf(v));
                    if (v > mejor) mejor = v;
                }
                writer.printf("%-17s: %s%n", cat, String.join(" - ", puntajes));
                writer.println("MEJOR: " + mejor);
                writer.println("-".repeat(50));
            }

            double mejorBot = bots.stream().mapToDouble(v -> v).filter(v -> v > 0).min().orElse(0.0);
            String secuenciaBots = bots.toString().replaceAll("[\\[\\]]", "").replace(",", " -");
            
            writer.printf("%-17s: %s%n", "100 bots", secuenciaBots);
            writer.println("MEJOR TIEMPO: " + mejorBot);
            writer.println("=".repeat(50));

            Files.deleteIfExists(Paths.get(ARCHIVO_TEMP));
            System.out.println("\nTodo guardado permanentemente.");
        } catch (IOException e) {
            System.out.println("Error al guardar: " + e.getMessage());
        }
    }

    private static void guardarRespaldo(List<Map<String, Double>> n, List<Double> b, int f) {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(ARCHIVO_TEMP))) {
            oos.writeObject(n);
            oos.writeObject(b);
            oos.writeInt(f);
        } catch (IOException ignored) {}
    }

    private static Map<String, Object> cargarRespaldo() {
        Map<String, Object> estado = new HashMap<>();
        File file = new File(ARCHIVO_TEMP);
        if (file.exists()) {
            try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(file))) {
                estado.put("normales", ois.readObject());
                estado.put("bots", ois.readObject());
                estado.put("fase", ois.readInt());
                return estado;
            } catch (Exception e) { 
                file.delete(); 
            }
        }
        estado.put("normales", new ArrayList<Map<String, Double>>());
        estado.put("bots", new ArrayList<Double>());
        estado.put("fase", 1);
        return estado;
    }
}