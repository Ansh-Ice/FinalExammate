package com.example.finalexam.Student;

import android.content.Context;
import android.content.Intent;
import android.view.*;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.finalexam.R;

import java.util.List;

public class QuizAdapter extends RecyclerView.Adapter<QuizAdapter.QuizViewHolder> {

    private List<QuizModel> quizList;
    private Context context;
    private String userId;
    public QuizAdapter(List<QuizModel> quizList, Context context) {
        this.quizList = quizList;
        this.context = context;
    }

    @NonNull
    @Override
    public QuizViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.quiz_item, parent, false);
        return new QuizViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull QuizViewHolder holder, int position) {
        QuizModel quiz = quizList.get(position);

        String title = quiz.getTitle() != null ? quiz.getTitle() : "Untitled";
        String subject = quiz.getSubject_Name() != null ? quiz.getSubject_Name() : "Unknown";
        String date = quiz.getScheduled_Date() != null ? quiz.getScheduled_Date() : "Not scheduled";

        holder.title.setText(title);
        holder.subject.setText("Subject: " + subject);
        holder.date.setText("Scheduled on: " + date);

        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(context, TakeQuizActivity.class);
            intent.putExtra("quizId", quiz.getId());
            intent.putExtra("userId;", quiz.getUserId());
            intent.putExtra("quizTitle", quiz.getTitle());
            intent.putExtra("subjectName", quiz.getSubject_Name());
            intent.putExtra("scheduledDate", quiz.getScheduled_Date());
            intent.putExtra("dueDate", quiz.getDueDate()); // ✅ Required to avoid error
            context.startActivity(intent);
        });

    }

    @Override
    public int getItemCount() {
        return quizList.size();
    }

    public static class QuizViewHolder extends RecyclerView.ViewHolder {
        TextView title, subject, date;

        public QuizViewHolder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.quizTitle);
            subject = itemView.findViewById(R.id.quizSubject);
            date = itemView.findViewById(R.id.quizDate);
        }
    }
}
