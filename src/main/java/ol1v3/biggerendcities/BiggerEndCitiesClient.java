package ol1v3.biggerendcities;


/** Client-only setup, called by each loader's client entry after {@link BiggerEndCities#init}. Never runs on a dedicated server. */
public final class BiggerEndCitiesClient {
    private BiggerEndCitiesClient() {
    }

    public static void init() {
        BiggerEndCities.LOG.info("{} client ready", BiggerEndCities.NAME);
    }
}
