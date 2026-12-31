package dev.ember.lite;

import android.app.Activity;
import android.content.Intent;
import android.speech.RecognizerIntent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import java.util.ArrayList;
import java.util.Collections;
import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=37)
public class LiteTest {
    @Test public void searchEscapesText() {
        String q = "గీతాలు & café + #1";
        for (Destination d : new Destination[]{Destination.YOUTUBE, Destination.MAPS, Destination.WEB}) {
            Intent i = d.open(q);
            assertEquals(Intent.ACTION_VIEW, i.getAction());
            assertEquals("https", i.getData().getScheme());
            assertEquals(q, i.getData().getQueryParameter(d == Destination.WEB ? "q" :
                    d == Destination.MAPS ? "query" : "search_query"));
        }
    }
    @Test public void draftsHaveNoRecipients() {
        Intent wa = Destination.WHATSAPP.open("hi");
        assertEquals("com.whatsapp", wa.getPackage());
        assertEquals(Intent.ACTION_SEND, wa.getAction());
        assertNull(wa.getData());
        assertEquals("hi", wa.getStringExtra(Intent.EXTRA_TEXT));
        Intent sms = Destination.MESSAGES.open("hello");
        assertEquals("smsto:",sms.getDataString());
        assertEquals("hello",sms.getStringExtra("sms_body"));
    }
    @Test public void dialOnly() {
        Intent i = Destination.PHONE.open("+1 202-555-0123");
        assertEquals(Intent.ACTION_DIAL, i.getAction());
        assertEquals("+12025550123", i.getData().getSchemeSpecificPart());
        for (String bad : new String[]{" ","*123#","123;4","1,23","call someone"}) {
            assertThrows(IllegalArgumentException.class, () -> Destination.PHONE.open(bad));
        }
    }
    private TextView find(View v,String text) {
        if (v instanceof TextView && text.contentEquals(((TextView)v).getText())) return (TextView)v;
        if (v instanceof ViewGroup) {
            ViewGroup group=(ViewGroup)v;
            for (int n=0; n<group.getChildCount(); n++) {
                TextView hit=find(group.getChildAt(n),text);
                if (hit!=null) return hit;
            }
        }
        return null;
    }
    @Test public void speechRequiresReviewAndDraftStaysInItsDestination() {
        try (var controller=Robolectric.buildActivity(MainActivity.class).setup()) {
            MainActivity a=controller.get();
            View root=a.getWindow().getDecorView();
            find(root,"WhatsApp").performClick();
            find(root,"Dictate").performClick();
            var speech=shadowOf(a).getNextStartedActivityForResult();
            assertEquals(RecognizerIntent.ACTION_RECOGNIZE_SPEECH,speech.intent.getAction());
            a.onActivityResult(speech.requestCode,Activity.RESULT_OK,new Intent().putStringArrayListExtra(
                    RecognizerIntent.EXTRA_RESULTS,new ArrayList<>(Collections.singletonList("draft"))));
            assertTrue(find(root,"draft") instanceof EditText);
            find(root,"Web").performClick();
            assertNull(find(root,"draft"));
            find(root,"WhatsApp").performClick();
            assertTrue(find(root,"draft") instanceof EditText);
            assertNull(shadowOf(a).getNextStartedActivityForResult());
        }
    }
}
