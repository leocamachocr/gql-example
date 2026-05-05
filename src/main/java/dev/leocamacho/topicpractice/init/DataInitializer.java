package dev.leocamacho.topicpractice.init;

import dev.leocamacho.topicpractice.jpa.entities.*;
import dev.leocamacho.topicpractice.jpa.repositories.*;
import dev.leocamacho.topicpractice.models.CommentTargetType;
import dev.leocamacho.topicpractice.models.KarmaVoteValue;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// ARQUITECTURA: Solo activo en perfil local — datos de prueba directamente vía repositorios
@Component
@Profile("local")
public class DataInitializer implements CommandLineRunner {

    private final CourseRepository courseRepository;
    private final TopicRepository topicRepository;
    private final QuestionRepository questionRepository;
    private final AnswerOptionRepository answerOptionRepository;
    private final UserRepository userRepository;
    private final UserAnswerRepository userAnswerRepository;
    private final TopicProgressRepository topicProgressRepository;
    private final CommentThreadRepository commentThreadRepository;
    private final CommentRepository commentRepository;
    private final KarmaVoteRepository karmaVoteRepository;

    public DataInitializer(CourseRepository courseRepository,
                           TopicRepository topicRepository,
                           QuestionRepository questionRepository,
                           AnswerOptionRepository answerOptionRepository,
                           UserRepository userRepository,
                           UserAnswerRepository userAnswerRepository,
                           TopicProgressRepository topicProgressRepository,
                           CommentThreadRepository commentThreadRepository,
                           CommentRepository commentRepository,
                           KarmaVoteRepository karmaVoteRepository) {
        this.courseRepository = courseRepository;
        this.topicRepository = topicRepository;
        this.questionRepository = questionRepository;
        this.answerOptionRepository = answerOptionRepository;
        this.userRepository = userRepository;
        this.userAnswerRepository = userAnswerRepository;
        this.topicProgressRepository = topicProgressRepository;
        this.commentThreadRepository = commentThreadRepository;
        this.commentRepository = commentRepository;
        this.karmaVoteRepository = karmaVoteRepository;
    }

    @Override
    public void run(String... args) {
        if (courseRepository.count() > 0) return; // evita duplicados en reinicios

        // ── Usuarios ─────────────────────────────────────────
        var ada = new UserEntity();
        ada.setName("Ada Lovelace");
        ada.setEmail("ada@test.com");
        userRepository.save(ada);

        var alan = new UserEntity();
        alan.setName("Alan Turing");
        alan.setEmail("alan@test.com");
        userRepository.save(alan);

        // ── Cursos ────────────────────────────────────────────
        var awsCourse = createCourse("AWS Cloud Practitioner",
                "Fundamentos de servicios AWS para el examen Cloud Practitioner");
        var springCourse = createCourse("Spring Boot Avanzado",
                "Patrones avanzados con Spring Boot 3 y Java moderno");

        // ── Tópicos AWS ───────────────────────────────────────
        var iam    = createTopic("IAM Roles", "Identity and Access Management", awsCourse);
        var s3     = createTopic("S3 Storage Classes", "Clases de almacenamiento en S3", awsCourse);
        var ec2    = createTopic("EC2 Basics", "Conceptos básicos de instancias EC2", awsCourse);
        var vpc    = createTopic("VPC Fundamentals", "Redes virtuales en AWS", awsCourse);

        // ── Tópicos Spring ────────────────────────────────────
        var aop    = createTopic("AOP y Proxies", "Programación orientada a aspectos", springCourse);
        var data   = createTopic("Spring Data JPA", "Repositorios y consultas avanzadas", springCourse);
        var sec    = createTopic("Spring Security", "Autenticación y autorización", springCourse);
        var test   = createTopic("Testing en Spring", "Tests de integración y unitarios", springCourse);

        // ── Preguntas y opciones por tópico ──────────────────
        List<TopicEntity> allTopics = List.of(iam, s3, ec2, vpc, aop, data, sec, test);
        List<List<QuestionEntity>> questionsByTopic = new ArrayList<>();

        for (var topic : allTopics) {
            var questions = createQuestionsForTopic(topic);
            questionsByTopic.add(questions);
        }

        // ── Comentarios de ejemplo ────────────────────────────
        var firstQuestion = questionsByTopic.get(0).get(0);
        var thread = new CommentThreadEntity();
        thread.setTargetType(CommentTargetType.QUESTION);
        thread.setTargetId(firstQuestion.getId());
        commentThreadRepository.save(thread);

        var comment1 = new CommentEntity();
        comment1.setAuthor(ada);
        comment1.setAuthorDisplayName(ada.getName());
        comment1.setContent("Excelente pregunta, muy relevante para el examen.");
        comment1.setThread(thread);
        comment1.setCreatedAt(LocalDateTime.now().minusHours(2));
        commentRepository.save(comment1);

        var comment2 = new CommentEntity();
        comment2.setAuthor(alan);
        comment2.setAuthorDisplayName(alan.getName());
        comment2.setContent("Concuerdo, además conviene revisar la documentación oficial.");
        comment2.setThread(thread);
        comment2.setCreatedAt(LocalDateTime.now().minusHours(1));
        commentRepository.save(comment2);

        var reply = new CommentEntity();
        reply.setAuthor(ada);
        reply.setAuthorDisplayName(ada.getName());
        reply.setContent("Gracias por el dato, lo revisaré.");
        reply.setThread(thread);
        reply.setParentComment(comment2);
        reply.setCreatedAt(LocalDateTime.now().minusMinutes(30));
        commentRepository.save(reply);

        var upvote = new KarmaVoteEntity();
        upvote.setComment(comment2);
        upvote.setVoter(ada);
        upvote.setValue(1);
        karmaVoteRepository.save(upvote);

        // ── Respuestas simuladas para Ada ─────────────────────
        // 2 tópicos LOW (mastery < 40): iam, s3
        simulateAnswers(ada, questionsByTopic.get(0), 1, 5);   // IAM: 1/5 = 20 → LOW
        simulateAnswers(ada, questionsByTopic.get(1), 1, 5);   // S3:  1/5 = 20 → LOW

        // 3 tópicos MEDIUM (41-70): ec2, vpc, aop
        simulateAnswers(ada, questionsByTopic.get(2), 3, 5);   // EC2: 3/5 = 60 → MEDIUM
        simulateAnswers(ada, questionsByTopic.get(3), 3, 5);   // VPC: 3/5 = 60 → MEDIUM
        simulateAnswers(ada, questionsByTopic.get(4), 3, 5);   // AOP: 3/5 = 60 → MEDIUM

        // 3 tópicos HIGH (>70): data, sec, test
        simulateAnswers(ada, questionsByTopic.get(5), 5, 5);   // Data: 5/5 = 100 → HIGH
        simulateAnswers(ada, questionsByTopic.get(6), 4, 5);   // Sec:  4/5 = 80  → HIGH
        simulateAnswers(ada, questionsByTopic.get(7), 4, 5);   // Test: 4/5 = 80  → HIGH
    }

    // ── Helpers privados ──────────────────────────────────────

    private CourseEntity createCourse(String name, String description) {
        var c = new CourseEntity();
        c.setName(name);
        c.setDescription(description);
        return courseRepository.save(c);
    }

    private TopicEntity createTopic(String name, String description, CourseEntity course) {
        var t = new TopicEntity();
        t.setName(name);
        t.setDescription(description);
        t.setCourse(course);
        return topicRepository.save(t);
    }

    private List<QuestionEntity> createQuestionsForTopic(TopicEntity topic) {
        var questions = new ArrayList<QuestionEntity>();

        // 3 preguntas MULTIPLE_CHOICE
        for (int i = 1; i <= 3; i++) {
            var q = new QuestionEntity();
            q.setContent("Pregunta MC #" + i + " sobre " + topic.getName());
            q.setType(QuestionType.MULTIPLE_CHOICE);
            q.setTopic(topic);
            var saved = questionRepository.save(q);
            createMcOptions(saved);
            questions.add(saved);
        }

        // 2 preguntas TRUE_FALSE
        for (int i = 1; i <= 2; i++) {
            var q = new QuestionEntity();
            q.setContent("Pregunta V/F #" + i + " sobre " + topic.getName());
            q.setType(QuestionType.TRUE_FALSE);
            q.setTopic(topic);
            var saved = questionRepository.save(q);
            createTfOptions(saved);
            questions.add(saved);
        }

        return questions;
    }

    private void createMcOptions(QuestionEntity question) {
        for (int i = 1; i <= 4; i++) {
            var opt = new AnswerOptionEntity();
            opt.setContent("Opción " + (char) ('A' + i - 1));
            opt.setCorrect(i == 1); // primera opción es la correcta
            opt.setQuestion(question);
            answerOptionRepository.save(opt);
        }
    }

    private void createTfOptions(QuestionEntity question) {
        var trueOpt = new AnswerOptionEntity();
        trueOpt.setContent("Verdadero");
        trueOpt.setCorrect(true);
        trueOpt.setQuestion(question);
        answerOptionRepository.save(trueOpt);

        var falseOpt = new AnswerOptionEntity();
        falseOpt.setContent("Falso");
        falseOpt.setCorrect(false);
        falseOpt.setQuestion(question);
        answerOptionRepository.save(falseOpt);
    }

    private void simulateAnswers(UserEntity user, List<QuestionEntity> questions,
                                  int correctCount, int totalCount) {
        int answered = 0;
        int corrects = 0;

        for (var question : questions) {
            if (answered >= totalCount) break;

            var options = answerOptionRepository.findByQuestionId(question.getId());
            if (options.isEmpty()) continue;

            boolean shouldBeCorrect = corrects < correctCount && (totalCount - answered) <= (correctCount - corrects + 1);
            int finalCorrects = corrects;
            AnswerOptionEntity chosen = options.stream()
                    .filter(o -> o.isCorrect() == (finalCorrects < correctCount))
                    .findFirst()
                    .orElse(options.get(0));

            var answer = new UserAnswerEntity();
            answer.setUser(user);
            answer.setQuestion(question);
            answer.setSelectedOption(chosen);
            answer.setCorrect(chosen.isCorrect());
            answer.setAnsweredAt(LocalDateTime.now().minusMinutes(answered));
            userAnswerRepository.save(answer);

            if (chosen.isCorrect()) corrects++;
            answered++;
        }

        // persiste el progreso calculado para este tópico
        if (answered > 0 && !questions.isEmpty()) {
            int score = (corrects * 100) / answered;
            var progress = new TopicProgressEntity();
            progress.setUser(user);
            progress.setTopic(questions.get(0).getTopic());
            progress.setCorrectAnswers(corrects);
            progress.setTotalAnswers(answered);
            progress.setMasteryScore(score);
            topicProgressRepository.save(progress);
        }
    }
}
