package ru.titanrussia.launcher;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** Запрос онлайна по протоколу SA-MP (пакет 'i'). */
final class ServerQuery {
    static int[] players(String host, int port) throws IOException {
        InetAddress address = InetAddress.getByName(host);
        byte[] ip = address.getAddress();
        if (ip.length != 4) throw new IOException("Нужен IPv4");

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(new byte[]{'S', 'A', 'M', 'P'});
        out.write(ip);
        out.write(port & 0xFF);
        out.write((port >> 8) & 0xFF);
        out.write('i');
        byte[] request = out.toByteArray();

        try (DatagramSocket socket = new DatagramSocket()) {
            socket.setSoTimeout(3000);
            socket.connect(address, port);
            socket.send(new DatagramPacket(request, request.length));
            DatagramPacket reply = new DatagramPacket(new byte[2048], 2048);
            socket.receive(reply);
            if (reply.getLength() < 16) throw new IOException("Короткий ответ");
            ByteBuffer data = ByteBuffer.wrap(reply.getData()).order(ByteOrder.LITTLE_ENDIAN);
            // 11 байт заголовка, 1 байт пароля, затем онлайн и максимум
            return new int[]{data.getShort(12) & 0xFFFF, data.getShort(14) & 0xFFFF};
        }
    }
}
