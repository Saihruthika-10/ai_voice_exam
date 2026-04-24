import java.io.*;
import java.net.*;
import java.util.*;
import org.json.JSONArray;
import org.json.JSONObject;

public class Main {

    public static void main(String[] args) {
        try {
            String regNo = "RA2311053010023A";

            Set<String> seen = new HashSet<>();
            Map<String, Integer> scores = new HashMap<>();

            // 🔁 Poll 10 times (0 to 9)
            for (int poll = 0; poll < 10; poll++) {

                System.out.println("Polling: " + poll);

                String urlStr = "https://devapigw.vidalhealthtpa.com/srm-quiz-task/quiz/messages"
                        + "?regNo=" + regNo + "&poll=" + poll;

                URL url = new URL(urlStr);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");

                BufferedReader br = new BufferedReader(
                        new InputStreamReader(conn.getInputStream()));

                String line;
                StringBuilder response = new StringBuilder();

                while ((line = br.readLine()) != null) {
                    response.append(line);
                }

                JSONObject obj = new JSONObject(response.toString());
                JSONArray events = obj.getJSONArray("events");

                // 🔍 Process events (REMOVE DUPLICATES)
                for (int i = 0; i < events.length(); i++) {

                    JSONObject event = events.getJSONObject(i);

                    String roundId = event.getString("roundId");
                    String participant = event.getString("participant");
                    int score = event.getInt("score");

                    String key = roundId + "-" + participant;

                    if (!seen.contains(key)) {
                        seen.add(key);
                        scores.put(participant,
                                scores.getOrDefault(participant, 0) + score);
                    }
                }

                // ⏳ 5 seconds delay
                Thread.sleep(5000);
            }

            // 📊 Leaderboard sorting
            List<Map.Entry<String, Integer>> list =
                    new ArrayList<>(scores.entrySet());

            list.sort((a, b) -> b.getValue() - a.getValue());

            System.out.println("\nLeaderboard:");

            JSONArray leaderboardArray = new JSONArray();

            for (Map.Entry<String, Integer> e : list) {
                System.out.println(e.getKey() + " -> " + e.getValue());

                JSONObject obj = new JSONObject();
                obj.put("participant", e.getKey());
                obj.put("totalScore", e.getValue());
                leaderboardArray.put(obj);
            }

            // 🧮 Total score
            int total = 0;
            for (int val : scores.values()) {
                total += val;
            }

            System.out.println("\nTotal Score: " + total);

            // 🚀 POST SUBMIT (FINAL STEP)
            URL postUrl = new URL("https://devapigw.vidalhealthtpa.com/srm-quiz-task/quiz/submit");

            HttpURLConnection postConn = (HttpURLConnection) postUrl.openConnection();
            postConn.setRequestMethod("POST");
            postConn.setRequestProperty("Content-Type", "application/json");
            postConn.setDoOutput(true);

            JSONObject finalObj = new JSONObject();
            finalObj.put("regNo", regNo);
            finalObj.put("leaderboard", leaderboardArray);
            finalObj.put("totalPollsMade", 10);    
            finalObj.put("submittedTotal", total);

            OutputStream os = postConn.getOutputStream();
            os.write(finalObj.toString().getBytes());
            os.flush();
            os.close();

            BufferedReader br2 = new BufferedReader(
                    new InputStreamReader(postConn.getInputStream()));

            StringBuilder postResponse = new StringBuilder();
            String line2;

            while ((line2 = br2.readLine()) != null) {
                postResponse.append(line2);
            }

            System.out.println("\nServer Response:");
            System.out.println(postResponse.toString());

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}