package m4;

/** Entry point of the M4 API, migration, read-rule and retention harness. */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) throws Exception {
        Checks checks = new Checks();

        System.out.println("== migration ==");
        MigrationChecks.run(checks);

        System.out.println("== retention ==");
        RetentionChecks.run(checks);

        System.out.println("== API ==");
        try (TestJwt jwt = new TestJwt();
             AppHarness app = new AppHarness(jwt)) {
            ApiChecks.run(checks, app, jwt);
            System.out.println("== parallel isolation and timeout ==");
            ParallelTimeoutChecks.run(checks, app, jwt);
        }

        System.out.println("== SOAP carrier, JMS MAC and exchange hop ==");
        CarrierMacChecks.run(checks);

        System.exit(checks.report());
    }
}
