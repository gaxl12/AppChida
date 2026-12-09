package mx.edu.uth.appchida;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Detiene el servicio desde la acción de la notificación.
 */
public class DetenerReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        context.stopService(new Intent(context, CapturaService.class));
    }
}
