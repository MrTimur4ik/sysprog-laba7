import java.awt.Desktop;
import java.io.*;
import java.net.*;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        String config = args.length == 0 ? "links.txt" : args[0];
        try (BufferedReader reader = new BufferedReader(new FileReader(config))) {
            String imageLine = reader.readLine();
            String musicLine = reader.readLine();
            if (imageLine == null || musicLine == null) {
                System.out.println("В links.txt должно быть две строки.");
                return;
            }

            String[] image = imageLine.trim().split("\\s+", 2);
            String[] music = musicLine.trim().split("\\s+", 2);
            if (image.length != 2 || music.length != 2) {
                System.out.println("Формат строки: ссылка путь_сохранения");
                return;
            }
            if (new File(image[1]).getCanonicalFile().equals(new File(music[1]).getCanonicalFile())) {
                System.out.println("Укажите разные пути для картинки и музыки.");
                return;
            }

            boolean[] ready = new boolean[2];
            Thread pictureThread = new Thread(() -> {
                ready[0] = save(image[0], image[1], "Картинка");
            });
            Thread musicThread = new Thread(() -> {
                ready[1] = save(music[0], music[1], "Музыка");
            });

            pictureThread.start();
            musicThread.start();
            pictureThread.join();
            musicThread.join();

            if (ready[0] && ready[1]) {
                System.out.println("Оба файла скачаны.");
                System.out.print("Открыть разрешённый MP3 в плеере? (да/нет): ");
                Scanner scanner = new Scanner(System.in);
                if (scanner.hasNextLine() && scanner.nextLine().trim().equalsIgnoreCase("да")) {
                    if (Desktop.isDesktopSupported()) {
                        Desktop.getDesktop().open(new File(music[1]));
                    } else {
                        System.out.println("Откройте файл вручную: " + music[1]);
                    }
                }
            }
        } catch (IOException | InterruptedException e) {
            System.out.println("Ошибка: " + e.getMessage());
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
        }
    }

    static boolean save(String address, String name, String title) {
        try {
            URL url = new URL(address);
            if (!url.getProtocol().equals("http") && !url.getProtocol().equals("https")) {
                throw new IOException("Нужна HTTP или HTTPS ссылка");
            }
            URLConnection connection = url.openConnection();
            connection.setConnectTimeout(15000);
            connection.setReadTimeout(30000);

            File file = new File(name);
            file.getAbsoluteFile().getParentFile().mkdirs();
            System.out.println(title + ": скачивание начато.");
            try (InputStream input = connection.getInputStream();
                 FileOutputStream output = new FileOutputStream(file)) {
                byte[] buffer = new byte[4096];
                int size;
                while ((size = input.read(buffer)) != -1) {
                    output.write(buffer, 0, size);
                }
            }

            System.out.println(title + ": сохранено в " + name);
            return true;
        } catch (IOException e) {
            System.out.println(title + ": " + e.getMessage());
            return false;
        }
    }
}
