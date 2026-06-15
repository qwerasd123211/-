package com.thermoguard.app.ui.history;

import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModelProvider;

import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.components.MarkerView;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.github.mikephil.charting.highlight.Highlight;
import com.github.mikephil.charting.interfaces.datasets.ILineDataSet;
import com.github.mikephil.charting.utils.MPPointF;
import com.thermoguard.app.R;
import com.thermoguard.app.data.local.entity.TemperatureLogEntity;
import com.thermoguard.app.databinding.FragmentHistoryBinding;
import com.thermoguard.app.util.CsvExporter;
import com.thermoguard.app.viewmodel.HistoryViewModel;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class HistoryFragment extends Fragment {

    private static final String TAG = "HistoryFragment";
    private HistoryViewModel viewModel;
    private FragmentHistoryBinding binding;

    private static final int[] COLORS = {0xFF00D4AA, 0xFF58A6FF, 0xFFFF6B35, 0xFF8B949E};
    private static final int MAX_CHART_POINTS = 300;
    private volatile List<TemperatureLogEntity> currentChartData = new ArrayList<>();
    private final Map<Long, String> sensorNameMap = new ConcurrentHashMap<>();
    private List<Long> activeIds = new ArrayList<>();
    private ExecutorService chartExecutor;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater i, @Nullable ViewGroup c, @Nullable Bundle b) {
        try {
            binding = FragmentHistoryBinding.inflate(i, c, false);
            return binding.getRoot();
        } catch (Exception e) {
            Log.e(TAG, "onCreateView崩溃", e);
            if (getContext() != null) {
                Toast.makeText(getContext(), "历史页面加载失败: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
            return new View(getContext());
        }
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle b) {
        super.onViewCreated(v, b);
        try {
            viewModel = new ViewModelProvider(this).get(HistoryViewModel.class);
            configureChart();
            setupChips();
            setupExport();

            viewModel.getActiveSensors().observe(getViewLifecycleOwner(), sensors -> {
                sensorNameMap.clear();
                for (com.thermoguard.app.data.local.entity.SensorConfigEntity s : sensors) {
                    sensorNameMap.put(s.id, s.sensorName);
                }
            });

            viewModel.getActiveSensorIds().observe(getViewLifecycleOwner(), ids -> {
                if (ids != null && !ids.isEmpty()) {
                    activeIds = ids;
                    loadChart();
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "onViewCreated崩溃", e);
            if (getContext() != null) {
                Toast.makeText(getContext(), "历史初始化失败: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        }
    }

    private void configureChart() {
        if (binding == null) return;
        binding.historyChart.setBackgroundColor(Color.parseColor("#0D1117"));
        binding.historyChart.setDrawGridBackground(false);
        binding.historyChart.setDrawBorders(false);
        binding.historyChart.setTouchEnabled(true);
        binding.historyChart.setDragEnabled(true);
        binding.historyChart.setScaleEnabled(true);
        binding.historyChart.setPinchZoom(true);
        binding.historyChart.setDoubleTapToZoomEnabled(true);
        binding.historyChart.getDescription().setEnabled(false);
        binding.historyChart.setNoDataText("暂无温度数据");
        binding.historyChart.setMaxVisibleValueCount(200);
        // Performance: limit visible points to avoid lag
        binding.historyChart.setMaxHighlightDistance(300);

        Legend l = binding.historyChart.getLegend();
        l.setTextColor(Color.parseColor("#E6EDF3"));
        l.setTextSize(12f);
        l.setForm(Legend.LegendForm.LINE);
        l.setHorizontalAlignment(Legend.LegendHorizontalAlignment.CENTER);
        l.setVerticalAlignment(Legend.LegendVerticalAlignment.BOTTOM);

        XAxis x = binding.historyChart.getXAxis();
        x.setPosition(XAxis.XAxisPosition.BOTTOM);
        x.setTextColor(Color.parseColor("#8B949E"));
        x.setGridColor(Color.parseColor("#30363D"));
        x.setAxisLineColor(Color.parseColor("#30363D"));
        x.setValueFormatter(new ValueFormatter() {
            public String getFormattedValue(float v) {
                return new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date((long) v));
            }
        });

        YAxis y = binding.historyChart.getAxisLeft();
        y.setTextColor(Color.parseColor("#8B949E"));
        y.setGridColor(Color.parseColor("#30363D"));
        y.setAxisLineColor(Color.parseColor("#30363D"));
        y.setAxisMinimum(-20f);
        y.setAxisMaximum(80f);

        binding.historyChart.getAxisRight().setEnabled(false);
        binding.historyChart.setMarker(new TooltipMarkerView(requireContext(), R.layout.tooltip_marker));
    }

    private void setupChips() {
        if (binding == null) return;
        binding.chipToday.setOnClickListener(v -> { viewModel.setTimeRange("today"); loadChart(); });
        binding.chipWeek.setOnClickListener(v -> { viewModel.setTimeRange("week"); loadChart(); });
        binding.chipMonth.setOnClickListener(v -> { viewModel.setTimeRange("month"); loadChart(); });
        binding.chipToday.setChecked(true);
        loadChart();
    }

    private void setupExport() {
        if (binding == null) return;
        binding.btnExportCsv.setOnClickListener(v -> {
            if (currentChartData.isEmpty()) {
                Toast.makeText(getContext(), "暂无数据可导出", Toast.LENGTH_SHORT).show();
                return;
            }
            try {
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
                String fn = sdf.format(new Date()) + "_温控数据.csv";
                CsvExporter.export(requireContext(), currentChartData, "传感器");
                Toast.makeText(getContext(), "已导出到 Downloads/" + fn, Toast.LENGTH_LONG).show();
            } catch (Exception e) {
                Toast.makeText(getContext(), "导出失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });

        binding.btnExportPdf.setOnClickListener(v -> {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
                String fn = sdf.format(new Date()) + "_温控报告.pdf";
                exportPdf(fn);
            } catch (Exception e) {
                Toast.makeText(getContext(), "PDF导出失败", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void exportPdf(String fileName) throws Exception {
        android.graphics.pdf.PdfDocument doc = new android.graphics.pdf.PdfDocument();
        android.graphics.pdf.PdfDocument.PageInfo pageInfo =
            new android.graphics.pdf.PdfDocument.PageInfo.Builder(595, 842, 1).create();
        android.graphics.pdf.PdfDocument.Page page = doc.startPage(pageInfo);
        android.graphics.Canvas canvas = page.getCanvas();
        android.graphics.Paint paint = new android.graphics.Paint();
        paint.setAntiAlias(true);

        // Title
        paint.setTextSize(28);
        paint.setFakeBoldText(true);
        paint.setColor(Color.parseColor("#00D4AA"));
        canvas.drawText("ThermoGuard 温控报告", 40, 60, paint);

        // Date
        paint.setTextSize(14);
        paint.setFakeBoldText(false);
        paint.setColor(Color.parseColor("#8B949E"));
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
        canvas.drawText("生成时间: " + sdf.format(new Date()), 40, 90, paint);
        canvas.drawText("数据点数: " + currentChartData.size(), 40, 110, paint);

        // Stats
        paint.setTextSize(13);
        paint.setColor(Color.parseColor("#E6EDF3"));
        String stats = binding.statMax.getText() + " / " + binding.statMin.getText() + " / " + binding.statAvg.getText();
        canvas.drawText("统计 (最高/最低/平均): " + stats, 40, 140, paint);

        // Sensor list
        paint.setTextSize(12);
        int y = 170;
        for (Map.Entry<Long, String> entry : sensorNameMap.entrySet()) {
            paint.setColor(Color.parseColor("#8B949E"));
            canvas.drawText(entry.getValue() + " (ID: " + entry.getKey() + ")", 40, y, paint);
            y += 18;
        }

        doc.finishPage(page);

        java.io.File dir = android.os.Environment.getExternalStoragePublicDirectory(
                android.os.Environment.DIRECTORY_DOWNLOADS);
        java.io.File file = new java.io.File(dir, fileName);
        java.io.FileOutputStream fos = new java.io.FileOutputStream(file);
        doc.writeTo(fos);
        fos.close();
        doc.close();

        Toast.makeText(getContext(), "PDF已导出到 Downloads/" + fileName, Toast.LENGTH_LONG).show();
    }

    private void loadChart() {
        if (binding == null) return;
        Long start = viewModel.getStartTime().getValue();
        Long end = viewModel.getEndTime().getValue();
        if (start == null || end == null) return;

        if (activeIds.isEmpty()) {
            binding.historyChart.setNoDataText("暂无传感器数据");
            return;
        }
        loadChartForIds(activeIds, start, end);
    }

    private void loadChartForIds(List<Long> ids, Long start, Long end) {
        if (chartExecutor == null || chartExecutor.isShutdown()) {
            chartExecutor = Executors.newSingleThreadExecutor();
        }
        chartExecutor.execute(() -> {
            List<TemperatureLogEntity> allLogs = viewModel.getMultiSensorChartDataSync(ids, start, end);
            if (allLogs == null || allLogs.isEmpty()) {
                if (binding != null) {
                    binding.historyChart.post(() -> {
                        if (binding != null) binding.historyChart.setNoDataText("暂无温度数据");
                    });
                }
                return;
            }
            currentChartData = allLogs;

            long rangeMs = end - start;
            long bucketMs = rangeMs / MAX_CHART_POINTS;
            if (bucketMs < 60000) bucketMs = 60000;

            List<ILineDataSet> sets = new ArrayList<>();
            for (int i = 0; i < ids.size(); i++) {
                long sid = ids.get(i);
                Map<Long, List<Float>> buckets = new java.util.HashMap<>();
                for (TemperatureLogEntity log : allLogs) {
                    if (log.sensorId == sid) {
                        long key = (log.recordedAt / bucketMs) * bucketMs;
                        buckets.computeIfAbsent(key, k -> new ArrayList<>()).add((float) log.temperature);
                    }
                }
                List<Entry> entries = new ArrayList<>();
                List<Integer> alertColors = new ArrayList<>();
                List<Long> sortedKeys = new ArrayList<>(buckets.keySet());
                java.util.Collections.sort(sortedKeys);
                for (long key : sortedKeys) {
                    List<Float> vals = buckets.get(key);
                    float avg = 0, max = -Float.MAX_VALUE;
                    for (float vv : vals) { avg += vv; if (vv > max) max = vv; }
                    avg /= vals.size();
                    entries.add(new Entry((float) key, avg));
                    alertColors.add(max > 35.0 ? 0xFFFF4444 : COLORS[i]);
                }
                if (!entries.isEmpty()) {
                    String sName = sensorNameMap.containsKey(sid) ? sensorNameMap.get(sid) : ("传感器 " + sid);
                    LineDataSet ds = new LineDataSet(entries, sName);
                    ds.setColor(COLORS[i]); ds.setLineWidth(2f); ds.setCircleRadius(2f);
                    ds.setCircleColors(alertColors); ds.setDrawValues(false);
                    ds.setMode(LineDataSet.Mode.LINEAR); ds.setDrawFilled(true);
                    ds.setFillColor(COLORS[i]); ds.setFillAlpha(30);
                    ds.setHighLightColor(Color.WHITE);
                    ds.setDrawCircles(entries.size() < 200);
                    sets.add(ds);
                }
            }
            LineData data = !sets.isEmpty() ? new LineData(sets) : null;
            if (binding != null) {
                binding.historyChart.post(() -> {
                    if (binding != null) {
                        if (data != null) {
                            binding.historyChart.setData(data);
                            binding.historyChart.invalidate();
                        } else {
                            binding.historyChart.setNoDataText("暂无温度数据");
                        }
                    }
                });
            }
        });
    }

    @Override public void onDestroyView() {
        super.onDestroyView();
        if (chartExecutor != null) {
            chartExecutor.shutdownNow();
            chartExecutor = null;
        }
        binding = null;
    }

    private static class TooltipMarkerView extends MarkerView {
        private final TextView tv;
        TooltipMarkerView(android.content.Context ctx, int layout) {
            super(ctx, layout);
            tv = new TextView(ctx);
            tv.setTextColor(Color.WHITE);
            tv.setTextSize(12);
            tv.setBackgroundColor(Color.parseColor("#AA161B22"));
            tv.setPadding(12, 8, 12, 8);
            addView(tv);
        }
        @Override public void refreshContent(Entry e, Highlight h) {
            String time = new SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())
                    .format(new Date((long) e.getX()));
            tv.setText(String.format(Locale.getDefault(), "%s\n%.1f°C", time, e.getY()));
            super.refreshContent(e, h);
        }
        @Override public MPPointF getOffset() {
            return new MPPointF(-(getWidth() / 2f), -getHeight() - 10);
        }
    }
}
