import android.content.Context
import android.content.Intent
import android.os.Build
import com.joeyzh.android.walletdemo.service.AliveService

object ServiceHelper {
    fun startAliveService(context: Context) {
        val intent = Intent(context, AliveService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(intent)
        } else {
            context.startService(intent)
        }
    }

    fun stopAliveService(context: Context) {
        val intent = Intent(context, AliveService::class.java)
        context.stopService(intent)
    }
}
