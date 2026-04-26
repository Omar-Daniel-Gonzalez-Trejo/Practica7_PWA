package com.redsocial.broker;

import java.io.*;
import java.net.*;
import java.util.Scanner;

public class ClienteREST {

    public static void main(String[] args) {

        Scanner sc = new Scanner(System.in);

        while (true) {
            try {
                System.out.print("Usuario: ");
                String u = sc.nextLine();

                System.out.print("Mensaje: ");
                String m = sc.nextLine();

                URL url = new URL("http://localhost:8080/publicar");

                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setDoOutput(true);

                String params = "usuario=" + URLEncoder.encode(u, "UTF-8") +
                                "&mensaje=" + URLEncoder.encode(m, "UTF-8");

                try (OutputStream os = conn.getOutputStream()) {
                    os.write(params.getBytes());
                }

                BufferedReader in = new BufferedReader(
                        new InputStreamReader(conn.getInputStream())
                );

                String line;
                while ((line = in.readLine()) != null) {
                    System.out.println(line);
                }

                in.close();

            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }
}