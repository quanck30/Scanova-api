package com.quan.scanova.lesson;

import com.quan.scanova.attendance.Attendance;

/*
      ファイル名：StudentLessonRow
      作成日：2026/12/10
      作成者：ディンビンクアン
 */
// B-03 で DB から読む1行（学生の出席情報と、その授業回・科目名・担当先生の氏名）
// LessonSessionRepository#findStudentLessons の JPQL がこの形で作る
public record StudentLessonRow(
        LessonSession lesson,
        Attendance attendance,
        // 科目名
        String subjectName,
        // 担当先生の姓・名（授業の今の担当先生）
        String teacherLastName,
        String teacherFirstName
) {
}
