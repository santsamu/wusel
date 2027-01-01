package de.wildundweich.wusel;

import android.view.View;
import android.webkit.WebView;
import android.widget.EditText;
import android.widget.FrameLayout;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class MainActivityTest {
    @Test public void setupValidatesOpensAndRemembersTheServer() {
        ActivityController<MainActivity> controller = Robolectric.buildActivity(MainActivity.class).setup();
        MainActivity activity = controller.get();
        EditText address = activity.findViewById(R.id.address);
        View connect = activity.findViewById(R.id.connect);
        FrameLayout viewer = activity.findViewById(R.id.viewer);
        assertEquals(ServerAddress.DEFAULT, address.getText().toString());

        address.setText("bad address");
        connect.performClick();
        assertNotNull(address.getError());
        assertEquals(0, viewer.getChildCount());

        String url = "http://192.168.1.24:8099/";
        address.setText(url);
        connect.performClick();
        WebView web = (WebView) viewer.getChildAt(0);
        assertEquals(url, shadowOf(web).getLastLoadedUrl());
        assertTrue(web.getSettings().getJavaScriptEnabled());
        assertTrue(web.getSettings().getDomStorageEnabled());
        activity.onBackPressed();
        assertEquals(View.VISIBLE, activity.findViewById(R.id.setup).getVisibility());
        connect.performClick();
        assertSame(web, viewer.getChildAt(0));
        assertEquals(View.GONE, activity.findViewById(R.id.setup).getVisibility());

        controller.pause().stop().destroy();
        MainActivity reopened = Robolectric.buildActivity(MainActivity.class).setup().get();
        FrameLayout reopenedViewer = reopened.findViewById(R.id.viewer);
        assertEquals(url, shadowOf((WebView) reopenedViewer.getChildAt(0)).getLastLoadedUrl());
    }
}
