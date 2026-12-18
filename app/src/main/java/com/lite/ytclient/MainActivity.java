package com.lite.ytclient;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import org.schabi.newpipe.extractor.InfoItem;
import org.schabi.newpipe.extractor.ServiceList;
import org.schabi.newpipe.extractor.linkhandler.SearchQueryHandler;
import org.schabi.newpipe.extractor.search.SearchInfo;
import org.schabi.newpipe.extractor.services.youtube.linkHandler.YoutubeSearchQueryHandlerFactory;
import org.schabi.newpipe.extractor.stream.StreamInfoItem;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final Handler ui = new Handler(Looper.getMainLooper());
    private ResultAdapter adapter;
    private TextView status;
    private EditText input;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        int pad = (int) (8 * getResources().getDisplayMetrics().density);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        input = new EditText(this);
        input.setHint("Buscar en YouTube");
        input.setSingleLine(true);
        input.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        bar.addView(input, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Button go = new Button(this);
        go.setText("Buscar");
        bar.addView(go);
        root.addView(bar);

        status = new TextView(this);
        root.addView(status);

        ListView list = new ListView(this);
        adapter = new ResultAdapter(this);
        list.setAdapter(adapter);
        root.addView(list, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);

        go.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { search(); }
        });
        input.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override public boolean onEditorAction(TextView v, int id, android.view.KeyEvent e) {
                search();
                return true;
            }
        });
        list.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override public void onItemClick(AdapterView<?> p, View v, int pos, long id) {
                StreamInfoItem it = adapter.getItem(pos);
                Intent i = new Intent(MainActivity.this, PlayerActivity.class);
                i.putExtra("url", it.getUrl());
                i.putExtra("title", it.getName());
                startActivity(i);
            }
        });
    }

    private void search() {
        final String q = input.getText().toString().trim();
        if (q.isEmpty()) return;
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        imm.hideSoftInputFromWindow(input.getWindowToken(), 0);
        status.setText("Buscando…");
        io.execute(new Runnable() {
            @Override public void run() {
                try {
                    SearchQueryHandler qh = ServiceList.YouTube.getSearchQHFactory().fromQuery(
                            q, Collections.singletonList(YoutubeSearchQueryHandlerFactory.VIDEOS), "");
                    SearchInfo info = SearchInfo.getInfo(ServiceList.YouTube, qh);
                    final List<StreamInfoItem> out = new ArrayList<>();
                    for (InfoItem it : info.getRelatedItems()) {
                        if (it instanceof StreamInfoItem) out.add((StreamInfoItem) it);
                    }
                    ui.post(new Runnable() {
                        @Override public void run() {
                            adapter.setItems(out);
                            status.setText(out.isEmpty() ? "Sin resultados" : "");
                        }
                    });
                } catch (final Throwable t) {
                    Log.e("YTLite", "Búsqueda falló", t);
                    ui.post(new Runnable() {
                        @Override public void run() { status.setText("Error: " + t); }
                    });
                }
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        io.shutdownNow();
    }
}
