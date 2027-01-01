package lab.app;

import lab.domain.GreetingService;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        String name = args.length == 0 ? "Gradle Architecture Lab" : args[0];
        System.out.println(new GreetingService().greet(name));
    }
}
