public class V {
    public static void main(String[] a) throws Exception {
        dalvik.system.PathClassLoader l = new dalvik.system.PathClassLoader(a[0], V.class.getClassLoader());
        for (int i = 1; i < a.length; i++) {
            try {
                Class.forName(a[i], true, l);
                System.out.println("OK " + a[i]);
            } catch (Throwable t) {
                String s = String.valueOf(t);
                System.out.println((t instanceof VerifyError ? "VERIFYERROR " : "OTHER ") + a[i] + " " + s.substring(0, Math.min(300, s.length())));
            }
        }
    }
}
