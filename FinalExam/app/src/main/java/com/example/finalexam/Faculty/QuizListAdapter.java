package com.example.finalexam.Faculty;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.finalexam.R;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.List;

public class QuizListAdapter extends ArrayAdapter<DocumentSnapshot> {
    private final Context context;
    private final List<DocumentSnapshot> quizList;

    public interface OnQuizActionListener {
        void onEdit(DocumentSnapshot quiz);
        void onDelete(DocumentSnapshot quiz);
        void onViewResult(DocumentSnapshot quiz);
    }

    private final OnQuizActionListener listener;

    public QuizListAdapter(Context context, List<DocumentSnapshot> quizList, OnQuizActionListener listener) {
        super(context, 0, quizList);
        this.context = context;
        this.quizList = quizList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.item_quiz_with_actions, parent, false);
        }

        DocumentSnapshot quiz = quizList.get(position);

        TextView tvTitle = convertView.findViewById(R.id.tvQuizTitle);
        tvTitle.setText(quiz.getString("title"));

        // 🔥 Click OR Long Press to view results
        convertView.setOnClickListener(v -> listener.onViewResult(quiz));
        convertView.setOnLongClickListener(v -> {
            listener.onViewResult(quiz);
            return true;
        });

        return convertView;
    }
}
