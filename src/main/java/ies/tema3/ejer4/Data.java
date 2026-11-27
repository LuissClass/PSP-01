package ies.tema3.ejer4;

import java.util.ArrayList;
import java.util.List;

public class Data {
    public volatile List<String> data = new ArrayList<>();

    public synchronized String consumir() {
        while(data.size() <= 0) {
            try {
                wait();
                return "Consumidor BLOQUEADO";
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
        }

        String msg = data.removeLast();
        notifyAll();
        return msg;
    }

    public synchronized String producir(String str) {
        while(data.size() >= 5) {
            try {
                wait();
                return "Productor BLOQUEADO";
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
        }

        data.add(str);
        notifyAll();
        return "";
    }
}
