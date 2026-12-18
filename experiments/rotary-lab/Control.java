package com.mag.anyauto;

import android.app.Activity;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;

public final class Control extends Activity {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        for (String name : new String[]{"Control A", "Control B", "Control C"}) {
            Button b = new Button(this);
            b.setText(name);
            b.setFocusable(true);
            root.addView(b);
        }
        setContentView(root);
    }
}
