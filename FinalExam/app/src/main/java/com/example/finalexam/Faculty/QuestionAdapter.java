package com.example.finalexam.Faculty;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import java.util.List;
import java.util.Map;

public class QuestionAdapter extends BaseAdapter {
    private Context context;
    private List<Map<String, Object>> questionList;

    public QuestionAdapter(Context context, List<Map<String, Object>> questionList) {
        this.context = context;
        this.questionList = questionList;
    }

    @Override
    public int getCount() {
        return questionList.size();
    }

    @Override
    public Object getItem(int position) {
        return questionList.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(android.R.layout.simple_list_item_2, parent, false);
        }

        TextView text1 = convertView.findViewById(android.R.id.text1);
        TextView text2 = convertView.findViewById(android.R.id.text2);

        Map<String, Object> item = questionList.get(position);
        String questionText = (String) item.get("text");
        String type = (String) item.get("type");
        Long points = (Long) item.get("points");
        List<String> options = (List<String>) item.get("options");

        text1.setText(questionText);
        String optStr = (options != null) ? options.toString() : "Loading options...";
        text2.setText("Type: " + type + " | Points: " + points + "\nOptions: " + optStr);

        return convertView;
    }
}