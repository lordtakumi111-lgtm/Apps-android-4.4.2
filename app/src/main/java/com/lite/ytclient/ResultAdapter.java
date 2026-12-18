package com.lite.ytclient;

import android.content.Context;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.schabi.newpipe.extractor.Image;
import org.schabi.newpipe.extractor.stream.StreamInfoItem;

import java.util.ArrayList;
import java.util.List;

class ResultAdapter extends BaseAdapter {
    private final Context ctx;
    private final List<StreamInfoItem> items = new ArrayList<>();

    ResultAdapter(Context c) { ctx = c; }

    void setItems(List<StreamInfoItem> l) {
        items.clear();
        items.addAll(l);
        notifyDataSetChanged();
    }

    @Override public int getCount() { return items.size(); }
    @Override public StreamInfoItem getItem(int i) { return items.get(i); }
    @Override public long getItemId(int i) { return i; }

    private int dp(int v) { return (int) (v * ctx.getResources().getDisplayMetrics().density); }

    private static class Row { ImageView img; TextView title; TextView sub; }

    @Override
    public View getView(int pos, View cv, ViewGroup parent) {
        Row r;
        if (cv == null) {
            LinearLayout l = new LinearLayout(ctx);
            l.setOrientation(LinearLayout.HORIZONTAL);
            l.setGravity(Gravity.CENTER_VERTICAL);
            l.setPadding(dp(6), dp(6), dp(6), dp(6));

            r = new Row();
            r.img = new ImageView(ctx);
            r.img.setScaleType(ImageView.ScaleType.CENTER_CROP);
            l.addView(r.img, new LinearLayout.LayoutParams(dp(128), dp(72)));

            LinearLayout col = new LinearLayout(ctx);
            col.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            cp.leftMargin = dp(10);
            r.title = new TextView(ctx);
            r.title.setTextSize(15);
            r.title.setMaxLines(2);
            r.title.setEllipsize(TextUtils.TruncateAt.END);
            r.sub = new TextView(ctx);
            r.sub.setTextSize(12);
            r.sub.setTextColor(0xFFAAAAAA);
            r.sub.setSingleLine(true);
            col.addView(r.title);
            col.addView(r.sub);
            l.addView(col, cp);
            l.setTag(r);
            cv = l;
        } else {
            r = (Row) cv.getTag();
        }
        StreamInfoItem it = items.get(pos);
        r.title.setText(it.getName());
        String up = it.getUploaderName() == null ? "" : it.getUploaderName();
        long d = it.getDuration();
        r.sub.setText(d > 0 ? up + "  •  " + fmt(d) : up);
        Thumbs.load(r.img, pickThumb(it));
        return cv;
    }

    private static String pickThumb(StreamInfoItem it) {
        List<Image> imgs = it.getThumbnails();
        if (imgs == null || imgs.isEmpty()) return null;
        Image best = null;
        for (Image i : imgs) {
            if (i.getHeight() >= 90 && (best == null || i.getHeight() < best.getHeight())) best = i;
        }
        if (best == null) best = imgs.get(0);
        return best.getUrl();
    }

    private static String fmt(long s) {
        long h = s / 3600, m = (s % 3600) / 60, sec = s % 60;
        return h > 0 ? String.format("%d:%02d:%02d", h, m, sec) : String.format("%d:%02d", m, sec);
    }
}
