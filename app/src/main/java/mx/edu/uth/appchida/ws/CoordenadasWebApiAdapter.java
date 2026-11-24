package mx.edu.uth.appchida.ws;

import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class CoordenadasWebApiAdapter {

    private static CoordenadasWebApiService apiService;
    private static final String BASE_URL = "https://gaxldev.com/ws_app/ws/";

    public static CoordenadasWebApiService getApiService() {
        if (apiService == null) {
            Retrofit retrofit = new Retrofit.Builder()
                    .baseUrl(BASE_URL)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();
            apiService = retrofit.create(CoordenadasWebApiService.class);
        }
        return apiService;
    }
}
