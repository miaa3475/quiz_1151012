package com.example.dynamic_durvey.service;

import java.util.*;
import java.time.LocalDate;
import java.util.stream.Collectors;
import com.example.dynamic_durvey.dto.SurveyForm;
import com.example.dynamic_durvey.entity.*;
import com.example.dynamic_durvey.enums.QuestionType;
import com.example.dynamic_durvey.exception.GlobalExceptionHandler.ConflictException;
import jakarta.persistence.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class SurveyService {
    @PersistenceContext private EntityManager em;
    private final JdbcTemplate db;
    public SurveyService(JdbcTemplate db) {
        this.db = db;
    }

    public boolean manages(String account) {
        return db.queryForObject("select count(*) from quiz_user where account=? and role='ADMIN'", Long.class, account) == 1;
    }

    private void check(boolean ok, String message) {
        if (!ok) throw new ConflictException(message);
    }

    private Quiz locked(long id) {
        Quiz quiz = em.find(Quiz.class, id, LockModeType.PESSIMISTIC_WRITE);
        check(quiz != null, "找不到問卷");
        return quiz;
    }

    private boolean deleted(long id) {
        return db.queryForObject("select count(*) from quiz_settings where quiz_id=? and deleted_at is not null",Long.class,id)>0;
    }

    public List<Long> favorites(String account) {
        return db.queryForList("""
            select f.quiz_id from quiz_favorite f join quiz q on q.id=f.quiz_id
            left join quiz_settings t on t.quiz_id=q.id
            where f.user_account=? and q.is_published=true and t.deleted_at is null
            """,Long.class,account);
    }

    public void favorite(String account,long id,boolean state) {
        var quiz=locked(id);
        check(quiz.getIsPublished() && !deleted(id),"問卷未公開");
        db.update("delete from quiz_favorite where user_account=? and quiz_id=?",account,id);
        if(state) db.update("insert into quiz_favorite(user_account,quiz_id) values(?,?)",account,id);
    }

    record Trash(long id,String title,String deletedAt) {}
    public List<Trash> trash(String account) {
        return db.query("""
            select q.id,q.title,t.deleted_at from quiz q join quiz_settings t on t.quiz_id=q.id
            where t.deleted_at is not null and (q.creator_account=? or ?=1) order by t.deleted_at desc
            """,(r,i)->new Trash(r.getLong(1),r.getString(2),r.getString(3)),account,manages(account)?1:0);
    }

    public void purge(String account, long id, String confirmation, String deletedAt) {
        var quiz = locked(id);
        if (!account.equals(quiz.getCreatorAccount()) && !manages(account))
            throw new AccessDeniedException("無權永久刪除這份問卷");
        check(String.format(Locale.ROOT, "Q-%04d", id).equals(confirmation), "確認編號不正確");
        check(deletedAt != null && db.queryForList(
                "select deleted_at from quiz_settings where quiz_id=? and deleted_at is not null",
                String.class, id).contains(deletedAt), "回收桶內容已變更，請重新整理後再試。");

        db.update("delete from quiz_answer_detail where submission_id in (select id from quiz_submission where quiz_id=?)", id);
        db.update("delete from quiz_submission where quiz_id=?", id);
        em.remove(quiz);
    }

    public void restore(String account,long id) {
        var quiz=locked(id);
        if(!account.equals(quiz.getCreatorAccount()) && !manages(account)) throw new AccessDeniedException("無權復原");
        check(deleted(id),"問卷不在回收桶");
        // A scheduled survey may have expired while in the trash.
        var removedOn = db.queryForObject("select deleted_at from quiz_settings where quiz_id=?",
                java.sql.Timestamp.class, id).toLocalDateTime().toLocalDate();
        if (quiz.getStoppedAt() == null && !quiz.getEndDate().isBefore(removedOn)) quiz.setIsPublished(false);
        db.update("update quiz_settings set deleted_at=null where quiz_id=?",id);
    }

    private Map<Long,Integer> jumps(long id) {
        Map<Long,Integer> result=new HashMap<>();
        db.query("""
            select j.option_id,j.target_no from quiz_jump j join question_option o on j.option_id=o.id
            join question q on o.question_id=q.id where q.quiz_id=?
            """,r->{result.put(r.getLong(1),r.getInt(2));},id);
        return result;
    }

    private Quiz managedSurvey(long id, String account) {
        Quiz quiz = locked(id);
        if (!account.equals(quiz.getCreatorAccount()) && !manages(account)) throw new AccessDeniedException("禁止管理其他會員的問卷");
        check(!deleted(id),"問卷已移至回收桶");
        return quiz;
    }

    private void requireEditable(Quiz quiz) {
        check(quiz.getStoppedAt() == null && (!quiz.getIsPublished() || quiz.getStartDate().isAfter(LocalDate.now())), "進行中的問卷不能移至回收桶，已停止或已結束的問卷不能修改");
        check(db.queryForObject("select count(*) from quiz_submission where quiz_id=?", Long.class,quiz.getId())==0,
                "已有回覆，無法修改或刪除");
    }

    public long save(SurveyForm form, String account) {
        var today = LocalDate.now();
        boolean fresh = form.id()==null || form.id()==0;
        Quiz quiz = fresh ? new Quiz() : managedSurvey(form.id(),account);
        boolean live = !fresh && accepting(quiz, today);
        check(!form.end().isBefore(today) && !form.end().isBefore(form.start()), "請檢查問卷日期");
        if (live) {
            check(form.published() && form.start().equals(quiz.getStartDate()), "進行中的問卷不能改為草稿或變更開始日期");
        } else {
            if (!fresh) requireEditable(quiz);
            check(!form.start().isBefore(today), "開始日期不可早於今天");
        }
        boolean preserve = live && db.queryForObject("select count(*) from quiz_submission where quiz_id=?", Long.class, quiz.getId()) > 0;
        String structureError = "問卷已有回覆，不能變更題目結構。請重新開啟編輯頁。";
        if (preserve) check(form.questions().size() == quiz.getQuestions().size(), structureError);
        var existingJumps = preserve ? jumps(quiz.getId()) : Map.<Long,Integer>of();
        if (fresh) quiz.setCreatorAccount(account);
        quiz.setTitle(form.title().strip());
        quiz.setDescription(form.description());
        quiz.setStartDate(form.start());
        quiz.setEndDate(form.end());
        quiz.setIsPublished(form.published());
        if (fresh) quiz.setQuestions(new ArrayList<>());
        else if (!preserve) quiz.getQuestions().clear();
        Map<QuestionOption,Integer> targets=new IdentityHashMap<>();
        int questionNo = 0;
        for (var item : form.questions()) {
            questionNo++;
            var type = switch(item.type()) {
                case "Q" -> QuestionType.SINGLE;
                case "M" -> QuestionType.MULTIPLE;
                case "S" -> QuestionType.STAR;
                case "L" -> QuestionType.SCALE;
                case "D" -> QuestionType.DROPDOWN;
                default -> QuestionType.TEXT;
            };
            check(type==QuestionType.TEXT ? item.options().isEmpty() : item.options().size()>=2, "請檢查題目選項");
            Question q;
            if (preserve) {
                q = quiz.getQuestions().stream().filter(old -> old.getId().equals(item.questId()))
                        .findFirst().orElseThrow(() -> new ConflictException(structureError));
                check(q.getQuestionNo() == questionNo && q.getType() == type && q.getIsRequired() == item.need()
                        && q.getOptions().size() == item.options().size(), structureError);
                q.setTitle(item.questName());
            } else {
                q = new Question(null,questionNo,item.questName(),type,item.need(),quiz,new ArrayList<>());
                quiz.getQuestions().add(q);
            }
            boolean numeric=type==QuestionType.STAR || type==QuestionType.SCALE;
            if(numeric) check(type==QuestionType.STAR ? item.options().size()==5 : item.options().size()<=10,"評分範圍錯誤");
            Set<String> labels = new HashSet<>();
            int number = 0;
            for (var opt : item.options()) {
                String label = opt.optionName().strip();
                check(labels.add(label), "選項不可重複");
                number++;
                if(numeric) check(label.equals(String.valueOf(number)),"量表必須由 1 連續編號");
                if (preserve) {
                    var existing = q.getOptions().stream().filter(old -> old.getId().equals(opt.code()))
                            .findFirst().orElseThrow(() -> new ConflictException(structureError));
                    check(existing.getOptionNo() == number && existingJumps.getOrDefault(existing.getId(),0)
                            .equals(Objects.requireNonNullElse(opt.jump(),0)), structureError);
                    existing.setOptionText(label);
                    continue;
                }
                var option=new QuestionOption(null,number,label,q);
                q.getOptions().add(option);
                if(opt.jump()!=null && opt.jump()!=0){
                    check((type==QuestionType.SINGLE || type==QuestionType.DROPDOWN)
                        && opt.jump()>q.getQuestionNo() && opt.jump()<=form.questions().size()+1,"跳題只能前往後續題目或結束");
                    targets.put(option,opt.jump());
                }
            }
        }
        em.persist(quiz);
        em.flush();
        db.update("delete from quiz_settings where quiz_id=?",quiz.getId());
        db.update("insert into quiz_settings(quiz_id,theme) values(?,?)",quiz.getId(),form.theme()==null?"#566d5e":form.theme());
        targets.forEach((opt,no)->db.update("insert into quiz_jump(option_id,target_no) values(?,?)",opt.getId(),no));
        return quiz.getId();
    }

    public void delete(Set<Long> ids, String account) {
        ids.stream().sorted().map(id -> managedSurvey(id,account)).forEach(q->{
            boolean ended = q.getIsPublished() && (q.getStoppedAt() != null || q.getEndDate().isBefore(LocalDate.now()));
            if (!ended) requireEditable(q);
            if(db.update("update quiz_settings set deleted_at=current_timestamp where quiz_id=?",q.getId())==0)
                db.update("insert into quiz_settings(quiz_id,deleted_at) values(?,current_timestamp)",q.getId());
        });
    }

    private boolean accepting(Quiz quiz, LocalDate day) {
        return quiz.getIsPublished() && quiz.getStoppedAt() == null
                && !day.isBefore(quiz.getStartDate()) && !day.isAfter(quiz.getEndDate());
    }

    public void stop(long id, String account) {
        Quiz quiz = managedSurvey(id, account);
        var now = java.time.LocalDateTime.now().withNano(0);
        check(accepting(quiz, now.toLocalDate()), "僅能停止進行中的問卷");
        quiz.setStoppedAt(now);
    }

    public void submit(long id, String account, SurveyForm.Reply reply) {
        Quiz quiz = locked(id);
        var today = LocalDate.now();
        check(!deleted(id) && accepting(quiz, today), "目前不開放填答");
        check(db.queryForObject("""
            select count(*) from quiz_submission s left join quiz_submission_profile p on p.submission_id=s.id
            where s.quiz_id=? and (s.user_account=? or lower(p.email)=lower(?))
            """, Long.class,id,account,reply.email())==0, "此帳號或 Email 已填寫過這份問卷");
        var s = new QuizSubmission(null,id,account,null);
        em.persist(s);
        db.update("insert into quiz_submission_profile(submission_id,name,phone,email,age) values(?,?,?,?,?)",
                s.getId(),reply.name(),reply.phone(),reply.email(),reply.age());
        check(reply.answers().keySet().equals(quiz.getQuestions().stream().map(Question::getId).collect(Collectors.toSet())),
                "題目已變更，請重新載入");
        var jumps=jumps(id);
        int next=1;
        for (var q : quiz.getQuestions().stream().sorted(Comparator.comparing(Question::getQuestionNo)).toList()) {
            String answer = reply.answers().get(q.getId());
            if(q.getQuestionNo()<next){
                check(answer.isBlank(),"請勿填答已跳過的題目");
                continue;
            }
            check(!q.getIsRequired() || !answer.isBlank(), "請完成必填題");
            if (answer.isBlank()) continue;
            if (q.getType()==QuestionType.TEXT) {
                em.persist(new QuizAnswerDetail(null,s.getId(),q.getId(),null,answer));
                continue;
            }
            var values = Arrays.asList(answer.split(";",-1));
            check((q.getType()==QuestionType.MULTIPLE || values.size()==1)
                    && new HashSet<>(values).size()==values.size(), "選項數量錯誤");
            for (String label : values) {
                var opt = q.getOptions().stream().filter(o->o.getOptionText().equals(label)).findFirst()
                        .orElseThrow(()->new ConflictException("選項不存在"));
                next=jumps.getOrDefault(opt.getId(),q.getQuestionNo()+1);
                em.persist(new QuizAnswerDetail(null,s.getId(),q.getId(),opt.getId(),null));
            }
        }
    }

    record Response(long id,String createdAt,String name,String phone,String email,String age,Map<Long,String> answers) {}
    record PublicView(long id,String theme,String title,String description,LocalDate start,LocalDate end,
                      boolean published,List<?> questions) {}
    record Summary(java.time.LocalDateTime stoppedAt,long id,String theme,String title,String description,LocalDate start,LocalDate end,
                   boolean published,List<?> questions,long total,Map<Long,Long> counts,Map<Long,Long> textCounts) {}
    record View(java.time.LocalDateTime stoppedAt,long id,String theme,String creator,String title,String description,LocalDate start,LocalDate end,boolean published,
                List<?> questions,List<Response> responses,long total,Map<Long,Long> counts) {}

    @Transactional(readOnly=true)
    public List<?> list(boolean manager, String account) {
        boolean own = manager && !manages(account);
        String filter = !manager ? " where q.isPublished=true" : own ? " where q.creatorAccount=:owner" : "";
        var query = em.createQuery("select q from Quiz q"+filter+" order by q.id desc",Quiz.class);
        if (own) query.setParameter("owner",account);
        Set<Long> hidden=new HashSet<>(db.queryForList("select quiz_id from quiz_settings where deleted_at is not null",Long.class));
        return query.getResultList().stream().filter(q->!hidden.contains(q.getId())).map(q->view(q,manager)).toList();
    }

    private Object view(Quiz quiz, boolean manager) {
        var jumps=jumps(quiz.getId());
        String theme=db.queryForList("select theme from quiz_settings where quiz_id=?",String.class,quiz.getId()).stream().findFirst().orElse("#566d5e");
        var questions = quiz.getQuestions().stream().sorted(Comparator.comparing(Question::getQuestionNo))
                .map(q->Map.of("questId",q.getId(),"questName",q.getTitle(),"need",q.getIsRequired(),
                    "type",switch(q.getType()){case STAR->"S";case SCALE->"L";case DROPDOWN->"D";case SINGLE->"Q";case MULTIPLE->"M";case TEXT->"T";},
                    "options",q.getOptions().stream().sorted(Comparator.comparing(QuestionOption::getOptionNo))
                        .map(o->Map.of("code",o.getId(),"jump",jumps.getOrDefault(o.getId(),0),"optionName",o.getOptionText())).toList())).toList();
        if (!manager && (!quiz.getIsPublished() || quiz.getStartDate().isAfter(LocalDate.now()))) {
            return new PublicView(quiz.getId(),theme,quiz.getTitle(),quiz.getDescription(),quiz.getStartDate(),
                    quiz.getEndDate(),quiz.getIsPublished(),questions);
        }
        long total = db.queryForObject("select count(*) from quiz_submission where quiz_id=?",Long.class,quiz.getId());
        Map<Long,Long> counts = new HashMap<>();
        db.query("""
            select d.selected_option_id,count(*) from quiz_answer_detail d join quiz_submission s on s.id=d.submission_id
            where s.quiz_id=? and d.selected_option_id is not null group by d.selected_option_id
            """, rs->{counts.put(rs.getLong(1),rs.getLong(2));},quiz.getId());
        if (!manager) {
            Map<Long,Long> textCounts = new HashMap<>();
            db.query("""
                select d.question_id,count(distinct s.id)
                from quiz_answer_detail d join quiz_submission s on s.id=d.submission_id
                where s.quiz_id=? and d.answer_text is not null group by d.question_id
                """, rs->{textCounts.put(rs.getLong(1),rs.getLong(2));},quiz.getId());
            return new Summary(quiz.getStoppedAt(),quiz.getId(),theme,quiz.getTitle(),quiz.getDescription(),quiz.getStartDate(),
                    quiz.getEndDate(),true,questions,total,counts,textCounts);
        }
        Map<Long,Response> responses = new LinkedHashMap<>();
        db.query("""
            select s.id,s.submit_time,coalesce(p.name,u.name),coalesce(p.phone,u.phone),coalesce(p.email,u.email),
                   coalesce(p.age,''),d.question_id,coalesce(d.answer_text,o.option_text)
            from quiz_submission s join quiz_user u on u.account=s.user_account
            left join quiz_submission_profile p on p.submission_id=s.id
            left join quiz_answer_detail d on d.submission_id=s.id
            left join question_option o on o.id=d.selected_option_id
            where s.quiz_id=? order by s.id desc,d.id
            """,rs->{
                long id=rs.getLong(1);
                if (!responses.containsKey(id)) responses.put(id,new Response(id,rs.getString(2),rs.getString(3),
                        rs.getString(4),rs.getString(5),rs.getString(6),new HashMap<>()));
                if (rs.getString(8)!=null) responses.get(id).answers().merge(rs.getLong(7),rs.getString(8),(a,b)->a+";"+b);
            },quiz.getId());
        return new View(quiz.getStoppedAt(),quiz.getId(),theme,quiz.getCreatorAccount(),quiz.getTitle(),quiz.getDescription(),quiz.getStartDate(),quiz.getEndDate(),
                quiz.getIsPublished(),questions,new ArrayList<>(responses.values()),total,counts);
    }
}
