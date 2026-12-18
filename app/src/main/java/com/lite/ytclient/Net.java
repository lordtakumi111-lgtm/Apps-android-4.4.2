package com.lite.ytclient;

import android.util.Log;

import org.conscrypt.Conscrypt;

import java.security.Provider;
import java.security.Security;

import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;

/** Android 4.4 trae TLS viejo: instalamos Conscrypt como proveedor por defecto. */
final class Net {
    private Net() {}

    static void installTls() {
        try {
            Provider p = Conscrypt.newProvider();
            Security.insertProviderAt(p, 1);
            SSLContext ctx = SSLContext.getInstance("TLS", p);
            ctx.init(null, null, null);
            SSLContext.setDefault(ctx);
            HttpsURLConnection.setDefaultSSLSocketFactory(ctx.getSocketFactory());
        } catch (Throwable t) {
            Log.w("YTLite", "No se pudo instalar Conscrypt", t);
        }
    }
}
