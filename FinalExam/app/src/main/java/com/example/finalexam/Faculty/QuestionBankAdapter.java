package com.example.finalexam.Faculty;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.finalexam.R;

import java.util.List;
import java.util.Map;
import java.util.Set;

public class QuestionBankAdapter extends RecyclerView.Adapter<QuestionBankAdapter.ViewHolder> {
    private final List<Map<String, Object>> questionList;
    private final Set<String> selectedIds;

    public QuestionBankAdapter(List<Map<String, Object>> questionList, Set<String> selectedIds) {
        this.questionList = questionList;
        this.selectedIds = selectedIds;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_question_bank, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Map<String, Object> question = questionList.get(position);
        String qId = (String) question.get("id");
        holder.cbSelect.setText((String) question.get("text"));
        holder.tvTypePoints.setText(question.get("type") + " | " + question.get("points") + " pts");

        holder.cbSelect.setOnCheckedChangeListener(null);
        holder.cbSelect.setChecked(selectedIds.contains(qId));

        holder.cbSelect.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) selectedIds.add(qId);
            else selectedIds.remove(qId);
        });

        holder.layoutOptions.removeAllViews();
        List<String> options = (List<String>) question.get("options");
        if (options != null) {
            for (String opt : options) {
                TextView optView = new TextView(holder.itemView.getContext());
                optView.setText("• " + opt);
                optView.setTextSize(14);
                optView.setTextColor(Color.DKGRAY);
                holder.layoutOptions.addView(optView);
            }
        }
    }

    @Override
    public int getItemCount() {
        return questionList.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        CheckBox cbSelect;
        TextView tvTypePoints;
        LinearLayout layoutOptions;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            cbSelect = itemView.findViewById(R.id.cbSelect);
            tvTypePoints = itemView.findViewById(R.id.tvTypePoints);
            layoutOptions = itemView.findViewById(R.id.layoutOptions);
        }
    }
}