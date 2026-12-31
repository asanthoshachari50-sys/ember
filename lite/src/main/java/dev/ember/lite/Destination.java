package dev.ember.lite;

import android.content.Intent;
import android.net.Uri;

enum Destination {
    YOUTUBE(R.string.hint), MAPS(R.string.maps_hint), WEB(R.string.hint),
    WHATSAPP(R.string.draft), MESSAGES(R.string.draft), PHONE(R.string.number);

    final int hint;
    Destination(int hint) { this.hint = hint; }

    Intent open(String value) {
        String text = value.trim();
        if (text.isEmpty()) throw new IllegalArgumentException();
        switch (this) {
            case YOUTUBE:
                return search("https://www.youtube.com/results", "search_query", text);
            case MAPS:
                return search("https://www.google.com/maps/search/?api=1", "query", text);
            case WEB:
                return search("https://www.google.com/search", "q", text);
            case WHATSAPP:
                return new Intent(Intent.ACTION_SEND).setPackage("com.whatsapp")
                        .setType("text/plain").putExtra(Intent.EXTRA_TEXT, text);
            case MESSAGES:
                return new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")).putExtra("sms_body", text);
            case PHONE:
                String digits = text.replaceAll("[ ()-]", "");
                if (!digits.matches("[+]?[0-9]{1,15}")) throw new IllegalArgumentException();
                return new Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", digits, null));
            default: throw new AssertionError(this);
        }
    }

    private static Intent search(String url, String key, String text) {
        Uri uri = Uri.parse(url).buildUpon().appendQueryParameter(key, text).build();
        return new Intent(Intent.ACTION_VIEW, uri);
    }
}
