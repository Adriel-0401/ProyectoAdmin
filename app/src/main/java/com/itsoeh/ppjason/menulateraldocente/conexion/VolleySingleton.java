package com.itsoeh.ppjason.menulateraldocente.conexion;

import android.content.Context;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.Volley;

/**
 * Thread-safe Volley request queue singleton that uses the application context
 * to avoid leaking Activity contexts.
 */
public class VolleySingleton {
    private static volatile VolleySingleton instance;
    private RequestQueue requestQueue;
    private final Context appContext;

    private VolleySingleton(Context ctx) {
        // use application context to avoid leaking activities
        this.appContext = ctx.getApplicationContext();
        this.requestQueue = Volley.newRequestQueue(this.appContext);
    }

    public static VolleySingleton getInstance(Context context) {
        if (instance == null) {
            synchronized (VolleySingleton.class) {
                if (instance == null) {
                    instance = new VolleySingleton(context);
                }
            }
        }
        return instance;
    }

    public RequestQueue getRequestQueue() {
        // lazy-check (constructed in ctor, but safe anyway)
        if (requestQueue == null) {
            requestQueue = Volley.newRequestQueue(appContext);
        }
        return requestQueue;
    }

    public <T> void addToRequestQueue(Request<T> req) {
        getRequestQueue().add(req);
    }
}
