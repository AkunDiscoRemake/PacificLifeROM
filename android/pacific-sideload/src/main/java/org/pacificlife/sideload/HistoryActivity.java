package org.pacificlife.sideload;

import android.app.Activity;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.ListView;

public class HistoryActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        ListView lv = new ListView(this);
        lv.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, History.all(this)));
        setContentView(lv);
    }
}
