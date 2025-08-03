package com.example.finalexam.Faculty;

import android.graphics.Color;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import com.example.finalexam.R;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.highlight.Highlight;
import com.github.mikephil.charting.listener.OnChartValueSelectedListener;
import com.github.mikephil.charting.utils.ColorTemplate;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

public class QuizOverviewFragment extends Fragment {
    private PieChart pieChart;
    private BarChart barChart; // Add this with the others at top

    private TextView tvStats;
    private FirebaseFirestore db;
    private String quizId;

    public QuizOverviewFragment(String quizId) {
        this.quizId = quizId;
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_quiz_overview, container, false);

        pieChart = view.findViewById(R.id.pieChart);
        barChart = view.findViewById(R.id.barChart);
        tvStats = view.findViewById(R.id.tvStats);
        db = FirebaseFirestore.getInstance();

        loadOverviewData();

        return view;
    }

    private void loadOverviewData() {
        db.collection("Student_response")
                .whereEqualTo("quiz_id", quizId)
                .get()
                .addOnSuccessListener(snapshot -> {
                    int total = snapshot.size();
                    if (total == 0) {
                        tvStats.setText("No responses submitted yet.");
                        return;
                    }

                    int passed = 0, failed = 0;
                    float max = -1, min = 101, totalScore = 0;

                    for (DocumentSnapshot doc : snapshot) {
                        double score = doc.getDouble("score");
                        totalScore += score;
                        if (score >= 50) passed++; else failed++;
                        if (score > max) max = (float) score;
                        if (score < min) min = (float) score;
                    }

                    float avg = totalScore / total;
                    tvStats.setText(String.format(Locale.getDefault(),
                            "Total Students: %d\nAverage Score: %.2f\nHighest: %.1f | Lowest: %.1f",
                            total, avg, max, min));

                    showPieChart(passed, failed);

                    List<Integer> allScores = new ArrayList<>();

                    for (DocumentSnapshot doc : snapshot) {
                        double score = doc.getDouble("score");
                        int intScore = (int) Math.round(score);
                        allScores.add(intScore);

                        totalScore += score;
                        if (score >= 50) passed++; else failed++;
                        if (score > max) max = (float) score;
                        if (score < min) min = (float) score;
                    }

                    setupBarChart(barChart, allScores);  // ✅ call it here
                });
    }

    private void showPieChart(int passed, int failed) {
        List<PieEntry> entries = new ArrayList<>();
        entries.add(new PieEntry(passed, "Passed"));
        entries.add(new PieEntry(failed, "Failed"));

        PieDataSet dataSet = new PieDataSet(entries, "Results");
        dataSet.setColors(ColorTemplate.MATERIAL_COLORS);
        PieData data = new PieData(dataSet);
        data.setValueTextSize(14f);

        pieChart.setData(data);
        pieChart.setCenterText("Pass vs Fail");
        pieChart.setCenterTextSize(18f);
        pieChart.getDescription().setEnabled(false);
        pieChart.animateY(1000);
        pieChart.invalidate();
    }

    private void setupBarChart(BarChart barChart, List<Integer> scores) {
        // Grouping score counts by score values
        Map<Integer, Integer> scoreCountMap = new TreeMap<>();
        for (int score : scores) {
            scoreCountMap.put(score, scoreCountMap.getOrDefault(score, 0) + 1);
        }

        List<BarEntry> entries = new ArrayList<>();
        int index = 0;
        for (Map.Entry<Integer, Integer> entry : scoreCountMap.entrySet()) {
            entries.add(new BarEntry(index++, entry.getValue()));
        }

        // Creating dataset for BarChart
        BarDataSet dataSet = new BarDataSet(entries, "Score Distribution");
        dataSet.setColors(ColorTemplate.COLORFUL_COLORS);
        BarData barData = new BarData(dataSet);
        barData.setBarWidth(0.9f);

        // Configuring BarChart
        barChart.setData(barData);
        barChart.setFitBars(true);
        barChart.getDescription().setEnabled(false);
        barChart.animateY(1000);
        barChart.invalidate();  // refresh

        // Customizing X-Axis Labels
        List<String> xLabels = new ArrayList<>();
        for (Integer score : scoreCountMap.keySet()) {
            xLabels.add(String.valueOf(score));  // Convert Integer to String
        }

        barChart.getXAxis().setValueFormatter(new com.github.mikephil.charting.formatter.ValueFormatter() {
            @Override
            public String getAxisLabel(float value, com.github.mikephil.charting.components.AxisBase axis) {
                int idx = Math.round(value);
                return (idx >= 0 && idx < xLabels.size()) ? xLabels.get(idx) : "";
            }
        });

        // Customizing Y-Axis Labels (formatting to add "students")
        barChart.getAxisLeft().setValueFormatter(new com.github.mikephil.charting.formatter.ValueFormatter() {
            @Override
            public String getAxisLabel(float value, com.github.mikephil.charting.components.AxisBase axis) {
                return Math.round(value) + " students";  // Add "students" suffix
            }
        });

        // Enable Y-Axis tooltips
        barChart.setTouchEnabled(true);
        barChart.setPinchZoom(true);
        barChart.setHighlightPerDragEnabled(true);
        barChart.setHighlightPerTapEnabled(true);

        // Tooltip on touch (highlighting the bar)
        barChart.setOnChartValueSelectedListener(new OnChartValueSelectedListener() {
            @Override
            public void onValueSelected(Entry e, Highlight h) {
                // Show tooltip on the selected bar
                // You can customize this tooltip further if needed
                float xVal = e.getX();
                float yVal = e.getY();
                String tooltip = "Score: " + xLabels.get((int) xVal) + "\nCount: " + Math.round(yVal) + " students";
                Toast.makeText(getContext(), tooltip, Toast.LENGTH_SHORT).show();  // or use a custom tooltip view
            }

            @Override
            public void onNothingSelected() {
                // Do nothing when no value is selected
            }
        });

    }
}
