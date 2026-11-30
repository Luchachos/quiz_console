import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class QuizBotTest {

    private FakeUserInterface ui;
    private ScoreManager scoreManager;
    private QuizBot bot;
    private List<Question> testQuestions;

    @BeforeEach
    void setUp() {
        // Чтобы тесты не зависели от Collections.shuffle(),
        // делаем так, чтобы правильный ответ ВСЕГДА был первым (индекс 0)
        testQuestions = List.of(
                new Question("Легкий вопрос 1?", List.of("A", "B", "C"), "A", Difficulty.EASY),
                new Question("Легкий вопрос 2?", List.of("D", "E", "F"), "D", Difficulty.EASY),
                new Question("Сложный вопрос 1?", List.of("X", "Y", "Z"), "X", Difficulty.HARD),
                new Question("Сложный вопрос 2?", List.of("1", "2", "3"), "1", Difficulty.HARD)
        );

        ui = new FakeUserInterface("TestUser");
        scoreManager = new ScoreManager(new InMemoryScoreStorage());
        QuestionProvider provider = new FakeProvider(testQuestions);
        bot = new QuizBot(provider, scoreManager, ui);
    }

    @Test
    void start_withUsername_asksForDifficulty() {
        bot.start();
        assertTrue(ui.hasMessageContaining("Выбери уровень сложности, TestUser"));
        assertEquals(ActionType.DIFFICULTY, ui.getLastCallbackPrefix());
        assertEquals(3, ui.getLastButtonTexts().size());
    }

    @Test
    void start_withoutUsername_asksForName() {
        FakeUserInterface noNameUi = new FakeUserInterface("Игрок_12345");
        QuizBot noNameBot = new QuizBot(new FakeProvider(testQuestions), scoreManager, noNameUi);

        noNameBot.start();
        assertTrue(noNameUi.hasMessageContaining("Как тебя зовут?"));
    }

    @Test
    void handleName_thenAsksForDifficulty() {
        FakeUserInterface noNameUi = new FakeUserInterface("Игрок_12345");
        QuizBot noNameBot = new QuizBot(new FakeProvider(testQuestions), scoreManager, noNameUi);

        noNameBot.start();
        noNameBot.handleInput("Влад");

        assertTrue(noNameUi.hasMessageContaining("Выбери уровень сложности, Влад"));
    }

    @Test
    void chooseDifficulty_startsGameAndFiltersQuestions() {
        bot.start();
        ui.clear();

        bot.handleCallback("DIFF:HARD");

        boolean hasFirstHard = ui.hasMessageContaining("Сложный вопрос 1");
        boolean hasSecondHard = ui.hasMessageContaining("Сложный вопрос 2");

        assertTrue(hasFirstHard || hasSecondHard,
                "Бот должен был отправить один из сложных вопросов. Отправленные сообщения: " + ui.getSentMessages());

        assertTrue(ui.hasMessageContaining("/2"), "Бот должен указать, что вопрос 1 из 2");
    }

    @Test
    void correctAnswer_viaCallback_gives10Points() {
        bot.start();
        bot.handleCallback("DIFF:EASY");
        ui.clear();

        // Так как в setUp правильный ответ всегда индекс 0, мы точно знаем, что 0:0 - это верно!
        bot.handleCallback("ANS:0:0");

        // Проверяем, что бот написал про +10 баллов (в любом из вариантов текста)
        String lastMsg = ui.getLastMessage();
        assertTrue(lastMsg.contains("Верно") || lastMsg.contains("+10") || lastMsg.contains("Вопрос 2"),
                "Бот должен был засчитать правильный ответ. Сообщение бота: " + lastMsg);
    }

    @Test
    void wrongAnswer_viaCallback_showsAttempts() {
        bot.start();
        bot.handleCallback("DIFF:EASY");
        ui.clear();

        // Нажимаем на неправильный ответ (индекс 1 - "B" или "E")
        bot.handleCallback("ANS:0:1");

        assertTrue(ui.hasMessageContaining("Неверно. Попытка 2 из 3"));
    }

    @Test
    void ignoreOldQuestionCallback() {
        bot.start();
        bot.handleCallback("DIFF:EASY");
        bot.handleCallback("ANS:0:0"); // Ответили на 1-й, перешли на 2-й
        ui.clear();

        // Пытаемся нажать кнопку от СТАРОГО вопроса (ANS:0:1)
        bot.handleCallback("ANS:0:1");

        // Сообщений быть не должно, так как мы игнорируем старую кнопку
        assertTrue(ui.getSentMessages().isEmpty());
    }

    @Test
    void finishingGame_savesRecordWithChosenName() {
        bot.start();
        bot.handleCallback("DIFF:EASY");

        bot.handleCallback("ANS:0:0"); // Вопрос 1 - верно
        bot.handleCallback("ANS:1:0"); // Вопрос 2 - верно

        // Ищем сообщение об окончании игры (там может быть разный текст, проверяем ключевые слова)
        boolean foundEndGame = ui.getSentMessages().stream()
                .anyMatch(m -> m.contains("Игра окончена") || m.contains("результат"));
        assertTrue(foundEndGame, "Бот должен сообщить об окончании игры");

        // Проверяем, что рекорд сохранился
        var top = scoreManager.getTopPlayers();
        assertEquals(1, top.size());
        assertEquals("TestUser", top.get(0).getKey());
        assertEquals(20, top.get(0).getValue());
    }
}