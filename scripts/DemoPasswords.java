import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class DemoPasswords {
    public static void main(String[] args) {
        var encoder = new BCryptPasswordEncoder();
        for (String account : new String[]{"ADMIN", "WAREHOUSE", "SALES"}) {
            String password = System.getenv("STOCKFLOW_DEMO_" + account);
            if (password == null || password.isBlank()) {
                throw new IllegalStateException("Demo credentials are missing");
            }
            System.out.println(encoder.encode(password));
        }
    }
}
