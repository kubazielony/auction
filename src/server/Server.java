package server;

public class Server {

    public static String datapath = "/Users/kubabinek/Desktop/auction/src/server/data.txt";
    public static AppService appService;

    public static void main(String[] args) {
        appService = new AppService();
        new Thread(() -> Connection.start(5002)).start();
    }
}
