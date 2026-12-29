package com.example.dynamic_durvey;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import java.net.URI;
import java.net.http.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AuthTest {
    @org.springframework.beans.factory.annotation.Autowired org.springframework.jdbc.core.JdbcTemplate db;
    @LocalServerPort int port;
    final HttpClient client = HttpClient.newHttpClient();

    String request(String path, String body, String token, int status) throws Exception {
        var req = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/" + (path.startsWith("surveys") ? path : "auth/"+path)));
        if (body != null) req.header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString(body));
        if (token != null) req.header("Authorization", "Bearer " + token);
        var res = client.send(req.build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(status, res.statusCode(), path);
        assertFalse(res.body().contains("password"));
        return res.body();
    }

    @org.springframework.test.context.jdbc.Sql({"file:survey-profile.sql","file:survey-stage3.sql"})
    @Test void accountLifecycle() throws Exception {
        String form = """
            {"account":"alice","password":"longpass123","name":"小明","phone":"0912345678","email":"a@example.com"}
            """;
        request("register", "{}", null, 400);
        request("register", form, null, 201);
        db.update("update quiz_user set role='ADMIN' where account='alice'");
        request("register", form.replace("alice","bob"), null, 409);
        request("register", form.replace("a@", "b@").replace("longpass","otherpass"), null, 409);
        String credentials = """
            {"account":"alice","password":"longpass123"}
            """;
        request("login", credentials.replace("longpass","otherpass"), null, 401);
        String login = request("login", credentials, null, 200);
        String token = new tools.jackson.databind.ObjectMapper().readTree(login).get("data").get("token").asString();
        request("me", null, null, 401);
        request("me", null, "invalid", 401);
        assertTrue(request("me", null, token, 200).contains("alice"));
        var mapper = new tools.jackson.databind.ObjectMapper();
        String today = java.time.LocalDate.now().toString();
        String formData = """
            {"title":"test","description":"demo","start":"DATE","end":"DATE","published":false,
             "questions":[{"questName":"pick","type":"M","need":true,"options":[{"optionName":"a"},{"optionName":"b"}]},{"questName":"note","type":"T","need":true,"options":[]}]}
            """.replace("DATE",today);
        request("surveys/save",formData,null,401);
        request("register",form.replace("alice","bob").replace("a@","bob@"),null,201);
        String bob = mapper.readTree(request("login",credentials.replace("alice","bob"),null,200)).get("data").get("token").asString();
        request("register",form.replace("alice","eve").replace("a@","eve@"),null,201);
        String eve = mapper.readTree(request("login",credentials.replace("alice","eve"),null,200)).at("/data/token").asString();
        String manage = "surveys?management=true";
        long draft = mapper.readTree(request("surveys/save",formData,bob,200)).get("data").asLong();
        long other = mapper.readTree(request("surveys/save",formData,eve,200)).get("data").asLong();
        assertEquals(1,mapper.readTree(request(manage,null,bob,200)).at("/data/surveys").size());
        assertEquals(2,mapper.readTree(request(manage,null,token,200)).at("/data/surveys").size());
        String edit = formData.replaceFirst("[{]", "{\"id\":"+draft+",");
        request("surveys/save",edit,eve,403);
        request("surveys/save",edit,bob,200);
        request("surveys/delete","["+draft+","+other+"]",bob,403);
        request("surveys/delete","["+draft+"]",bob,200);
        request("surveys/delete","["+other+"]",token,200);
        var id = mapper.readTree(request("surveys/save",formData,token,200)).get("data").asLong();
        assertFalse(request("surveys",null,bob,200).contains("pick"));
        request("surveys/delete","["+id+"]",token,200);
        id = mapper.readTree(request("surveys/save",formData,eve,200)).get("data").asLong();
        request("surveys/save",formData.replace("false","true").replace("{\"title","{\"id\":"+id+",\"title"),eve,200);
        var q = mapper.readTree(request("surveys",null,null,200)).at("/data/surveys/0/questions/0/questId").asLong();
        var textId = mapper.readTree(request("surveys",null,null,200)).at("/data/surveys/0/questions/1/questId").asLong();
        String response = """
            {"name":"Person","email":"private@example.com","phone":"0912345678","age":"25","answers":{"KEY":"a;b","NOTE":"private-comment"}}
            """.replace("KEY",""+q).replace("NOTE",""+textId);
        String path = "surveys/"+id+"/responses";
        request(path,response.replace("a;b","bad"),bob,409);
        request(path,response,bob,200);
        request(path,response,bob,409);
        assertTrue(request(manage,null,eve,200).contains("private-comment"));
        assertFalse(request(manage,null,bob,200).contains("private-comment"));
        assertFalse(request("surveys",null,null,200).contains("private@example.com"));
        for (String viewer : new String[]{null, bob, token}) {
            String url = "surveys";
            var publicQuiz = mapper.readTree(request(url,null,viewer,200)).at("/data/surveys/0");
            assertTrue(publicQuiz.has("questions"));
            assertEquals(1, publicQuiz.get("total").asInt());
            assertEquals(2, publicQuiz.get("counts").size());
            assertEquals(1, publicQuiz.get("textCounts").get(""+textId).asInt());
            assertFalse(publicQuiz.toString().contains("private-comment"));
            assertFalse(publicQuiz.has("responses"));
            assertFalse(publicQuiz.toString().contains("private@example.com"));
            assertFalse(publicQuiz.toString().contains("a;b"));
        }
        String future = java.time.LocalDate.now().plusDays(1).toString();
        request("surveys/save",formData.replace(today,future).replace("false","true"),token,200);
        var upcoming = mapper.readTree(request("surveys",null,null,200)).at("/data/surveys/0");
        assertEquals(future, upcoming.get("start").asString());
        assertFalse(upcoming.has("counts"));
        assertFalse(upcoming.has("total"));
        var managed = mapper.readTree(request("surveys?management=true",null,token,200)).at("/data/surveys/1");
        assertEquals(1,managed.get("total").asInt());
        assertEquals(2,managed.get("counts").size());
        assertTrue(managed.get("responses").toString().contains("private-comment"));
        assertTrue(managed.get("responses").toString().contains("a;b"));
        request("surveys/delete","["+id+"]",token,409);
        String member="surveys/member/";
        assertTrue(request(member+"history",null,bob,200).contains("private-comment"));
        assertFalse(request(member+"history",null,eve,200).contains("private-comment"));
        request(member+"users",null,bob,403);
        request(member+"users",null,token,200);
        String disable=mapper.writeValueAsString(java.util.Map.of("account","bob","enabled",false));
        request(member+"users",disable,eve,403);
        request(member+"users",disable.replace("bob","alice"),token,409);
        request(member+"users",disable,token,200);
        request("me",null,bob,401);
        request("login",credentials.replace("alice","bob"),null,401);
        request(member+"users",disable.replace("false","true"),token,200);
        request("me",null,bob,401);
        request("login",credentials.replace("alice","bob"),null,200);
        String profile=mapper.writeValueAsString(java.util.Map.of("name","NewName","phone","0911000000","email","new@example.com"));
        request(member+"profile",profile,eve,200);
        assertTrue(request(member+"profile",null,eve,200).contains("NewName"));
        String change=mapper.writeValueAsString(java.util.Map.of("current","longpass123","next","otherpass123"));
        request(member+"password",change.replace("long","wrong"),eve,409);
        request(member+"password",change,eve,200);
        request("me",null,eve,401);
        request("login",credentials.replace("alice","eve"),null,401);
        request("login",credentials.replace("alice","eve").replace("long","other"),null,200);
        String advanced = """
            {"title":"advanced","description":"test","theme":"#403060","start":"DATE","end":"DATE","published":false,
            "questions":[{"questName":"go","type":"D","need":true,"options":[{"optionName":"skip","jump":3},{"optionName":"all"}]},
            {"questName":"stars","type":"S","need":true,"options":[{"optionName":"1"},{"optionName":"2"},{"optionName":"3"},{"optionName":"4"},{"optionName":"5"}]},
            {"questName":"scale","type":"L","need":true,"options":[{"optionName":"1"},{"optionName":"2"}]}]}
            """.replace("DATE",today);
        request("surveys/save",advanced.replace("jump\":3","jump\":1"),token,409);
        long aid=mapper.readTree(request("surveys/save",advanced,token,200)).get("data").asLong();
        request("surveys/delete","["+aid+"]",token,200);
        assertTrue(request("surveys/trash",null,token,200).contains("advanced"));
        String regular=mapper.readTree(request("login",credentials.replace("alice","bob"),null,200)).at("/data/token").asString();
        assertFalse(request("surveys/trash",null,regular,200).contains("advanced"));
        request("surveys/"+aid+"/restore","{}",regular,403);
        request("surveys/"+aid+"/restore","{}",token,200);
        request("surveys/save",advanced.replace("false","true").replace("{\"title","{\"id\":"+aid+",\"title"),token,200);
        String link="surveys/"+aid;
        request(link+"/favorite","true",regular,200);
        assertEquals(aid,mapper.readTree(request("surveys",null,regular,200)).at("/data/favorites/0").asLong());
        assertEquals(0,mapper.readTree(request("surveys",null,token,200)).at("/data/favorites").size());
        request(link+"/favorite","false",regular,200);
        var data=mapper.readTree(request("surveys",null,null,200)).at("/data/surveys/0");
        assertEquals("#403060",data.get("theme").asString());
        assertEquals(3,data.at("/questions/0/options/0/jump").asInt());
        String reply="""
            {"name":"Sample","phone":"0912345678","email":"sample@example.com","answers":{"A":"skip","B":"","C":"2"}}
            """.replace("A",data.at("/questions/0/questId").asString()).replace("B",data.at("/questions/1/questId").asString()).replace("C",data.at("/questions/2/questId").asString());
        request(link+"/responses",reply.replace("skip","all"),regular,409);
        request(link+"/responses",reply.replace("\"\"","\"5\""),regular,409);
        request(link+"/responses",reply,regular,200);
        request(link+"/responses",reply.replace("skip","all").replace("\"\"","\"5\"").replace("sample@","second@"),token,200);
        assertEquals(2,mapper.readTree(request("surveys",null,null,200)).at("/data/surveys/0/total").asInt());
        request("surveys/delete","["+aid+"]",token,409);
        var live = (tools.jackson.databind.node.ObjectNode) mapper.readTree(request("surveys?management=true",null,token,200)).at("/data/surveys/0");
        var originalAnswers = live.get("responses").deepCopy();
        live.put("title","advanced updated");
        ((tools.jackson.databind.node.ObjectNode)live.at("/questions/0")).put("questName","updated");
        ((tools.jackson.databind.node.ObjectNode)live.at("/questions/0/options/0")).put("optionName","skip updated");
        request("surveys/save",live.toString(),regular,403);
        request("surveys/save",live.toString(),token,200);
        var afterEdit = mapper.readTree(request("surveys?management=true",null,token,200)).at("/data/surveys/0");
        assertEquals(live.get("questions"),afterEdit.get("questions"));
        assertEquals(originalAnswers.toString().replace("skip","skip updated"),afterEdit.get("responses").toString());
        assertEquals(live.get("counts"),afterEdit.get("counts"));
        request("surveys/save",live.toString().replace("\"jump\":3","\"jump\":2"),token,409);
        request(link+"/stop","{}",regular,403);
        request(link+"/stop","{}",token,200);
        request(link+"/stop","{}",token,409);
        request(link+"/responses",reply.replace("sample@", "late@"),eve,401);
        String lateToken=mapper.readTree(request("login",credentials.replace("alice","eve").replace("long","other"),null,200)).at("/data/token").asString();
        request(link+"/responses",reply.replace("sample@", "late@"),lateToken,409);
        var stopped = mapper.readTree(request("surveys",null,null,200)).at("/data/surveys/0");
        assertFalse(stopped.get("stoppedAt").isNull());
        assertEquals(today, stopped.get("end").asString());
        assertEquals(2, stopped.get("total").asInt());
        request("surveys/delete","["+aid+"]",token,200);
        request(link+"/restore","{}",token,200);
        assertEquals(stopped, mapper.readTree(request("surveys",null,null,200)).at("/data/surveys/0"));
        request(link+"/responses",reply.replace("sample@", "late@"),lateToken,409);
        db.update("update quiz set stopped_at=null where id=?", aid);
        var yesterday = java.time.LocalDate.now().minusDays(1);
        db.update("update quiz set start_date=?, end_date=? where id=?",yesterday,yesterday,aid);
        String before = request("surveys",null,null,200);
        request("surveys/delete","["+aid+"]",regular,403);
        request("surveys/delete","["+aid+"]",token,200);
        assertFalse(request("surveys",null,null,200).contains("advanced"));
        assertTrue(request("surveys/trash",null,token,200).contains("advanced"));
        request(link+"/restore","{}",token,200);
        assertEquals(mapper.readTree(before),mapper.readTree(request("surveys",null,null,200)));
        assertEquals(2,mapper.readTree(request("surveys?management=true",null,token,200)).at("/data/surveys/0/responses").size());
        request(link+"/responses",reply,regular,409);
        String purge = link+"/purge";
        String code = "Q-%04d".formatted(aid);
        String stale = mapper.writeValueAsString(java.util.Map.of("confirmation",code,"deletedAt","stale"));
        request(purge,stale,token,409);
        request(link+"/favorite","true",regular,200);
        request("surveys/delete","["+aid+"]",token,200);
        String removed = mapper.readTree(request("surveys/trash",null,token,200)).at("/data").valueStream()
                .filter(item -> item.get("id").asLong()==aid).findFirst().orElseThrow().get("deletedAt").asString();
        String confirmation = mapper.writeValueAsString(java.util.Map.of("confirmation",code,"deletedAt",removed));
        request(purge,confirmation,regular,403);
        request(purge,stale,token,409);
        request(purge,confirmation.replace(code,"wrong"),token,409);
        var submissions = db.queryForList("select id from quiz_submission where quiz_id=?",Long.class,aid);
        assertEquals(2,submissions.size());
        request(purge,confirmation,token,200);
        request(purge,confirmation,token,409);
        request(link+"/restore","{}",token,409);
        assertFalse(request("surveys/trash",null,token,200).contains("advanced"));
        for (String table : java.util.List.of("quiz_submission","question","quiz_settings","quiz_favorite"))
            assertEquals(0,db.queryForObject("select count(*) from "+table+" where quiz_id=?",Integer.class,aid));
        for (long sid : submissions)
            for (String table : java.util.List.of("quiz_answer_detail","quiz_submission_profile"))
                assertEquals(0,db.queryForObject("select count(*) from "+table+" where submission_id=?",Integer.class,sid));
        assertTrue(request(member+"history",null,regular,200).contains("private-comment"));
    }
}
