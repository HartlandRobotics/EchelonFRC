package org.hartlandrobotics.echelonFRC;

import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.RequiresApi;
import androidx.lifecycle.ViewModelProvider;


import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import org.apache.commons.lang3.StringEscapeUtils;
import org.apache.commons.lang3.StringUtils;
//import org.apache.commons.text.StringEscapeUtils;
import org.hartlandrobotics.echelonFRC.configuration.AdminSettings;
import org.hartlandrobotics.echelonFRC.configuration.AdminSettingsProvider;
import org.hartlandrobotics.echelonFRC.database.entities.Match;
import org.hartlandrobotics.echelonFRC.database.entities.MatchResult;
import org.hartlandrobotics.echelonFRC.database.entities.MatchResultWithTeamMatch;
import org.hartlandrobotics.echelonFRC.database.entities.PitScout;
import org.hartlandrobotics.echelonFRC.database.entities.Team;
import org.hartlandrobotics.echelonFRC.models.MatchResultViewModel;
import org.hartlandrobotics.echelonFRC.models.PitScoutViewModel;
import org.hartlandrobotics.echelonFRC.status.BlueAllianceStatus;
import org.hartlandrobotics.echelonFRC.utilities.FileUtilities;
import org.hartlandrobotics.echelonFRC.utilities.RoleUtilities;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class ExportActivity extends EchelonActivity {

    private LinearLayout rightLayout;

    private Button exportCaptainsMatchResultsButton;
    private Button exportRedOneMatchResultsButton;
    private Button exportRedTwoMatchResultsButton;
    private Button exportRedThreeMatchResultsButton;
    private Button exportBlueOneMatchResultsButton;
    private Button exportBlueTwoMatchResultsButton;
    private Button exportBlueThreeMatchResultsButton;
    private Button exportPitScoutResultsButton;
    private Button importCSVMatchButton;
    private Button exportTableauResultsButton;
    private MatchResultViewModel matchResultViewModel;

    private boolean hasSelectedSeason;

    private boolean isRed1;
    private boolean isRed2;
    private boolean isRed3;

    private boolean isBlue1;
    private boolean isBlue2;
    private boolean isBlue3;

    AdminSettings adminSettings;
    String role;


    public static void launch(Context context) {
        Intent intent = new Intent(context, ExportActivity.class);
        context.startActivity(intent);
    }

    @RequiresApi(api = Build.VERSION_CODES.O)
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_export);
        setupToolbar("Export Data");

        adminSettings = AdminSettingsProvider.getAdminSettings(this);
        role = adminSettings.getDeviceRole();
        isRed1 = role.equalsIgnoreCase("Red1");
        isRed2 = role.equalsIgnoreCase("Red2");
        isRed3 = role.equalsIgnoreCase("Red3");
        isBlue1 = role.equalsIgnoreCase("Blue1");
        isBlue2 = role.equalsIgnoreCase("Blue2");
        isBlue3 = role.equalsIgnoreCase("Blue3");

        matchResultViewModel = new ViewModelProvider(this).get(MatchResultViewModel.class);

        exportRedOneMatchResultsButton = findViewById(R.id.exportRedOneMatchResults);
        exportRedOneMatchResultsButton.setVisibility(isRed1 ? View.VISIBLE : View.GONE);

        exportRedTwoMatchResultsButton = findViewById(R.id.exportRedTwoMatchResults);
        exportRedTwoMatchResultsButton.setVisibility(isRed2 ? View.VISIBLE : View.GONE);

        exportRedThreeMatchResultsButton = findViewById(R.id.exportRedThreeMatchResults);
        exportRedThreeMatchResultsButton.setVisibility(isRed3 ? View.VISIBLE : View.GONE);

        exportBlueOneMatchResultsButton = findViewById(R.id.exportBlueOneMatchResults);
        exportBlueOneMatchResultsButton.setVisibility(isBlue1 ? View.VISIBLE : View.GONE);

        exportBlueTwoMatchResultsButton = findViewById(R.id.exportBlueTwoMatchResults);
        exportBlueTwoMatchResultsButton.setVisibility(isBlue2 ? View.VISIBLE : View.GONE);

        exportBlueThreeMatchResultsButton = findViewById(R.id.exportBlueThreeMatchResults);
        exportBlueThreeMatchResultsButton.setVisibility(isBlue3 ? View.VISIBLE : View.GONE);

        exportCaptainsMatchResultsButton = findViewById(R.id.exportCaptainsMatchResults);
        exportCaptainsMatchResultsButton.setVisibility(RoleUtilities.isAdminTablet(role) ? View.VISIBLE : View.GONE);

        exportPitScoutResultsButton = findViewById(R.id.exportPitScouting);
        exportPitScoutResults();

        importCSVMatchButton = findViewById(R.id.importMatchCSV);
        setupCSVImportButton();

        setupExportCSVButton();

        exportTableauResultsButton = findViewById(R.id.exportTableau);
        exportTableauResultsButton.setOnClickListener((view) -> {
            try {
                exportTableauResults("matchResultsTableau.csv");
                Toast.makeText(this, "export Tableau Matches: ", Toast.LENGTH_LONG).show();

            } catch (RuntimeException e) {
                String message = e.getLocalizedMessage();
                Toast.makeText(this, "export Tableau Matches error: " + message, Toast.LENGTH_LONG).show();
            }
        });

        rightLayout = findViewById(R.id.right_column);
        if (!RoleUtilities.isAdminTablet(role)) {
            rightLayout.setVisibility(View.GONE);
        }

    }

    public void exportMatchResults(String fileName) throws RuntimeException {
        Context appContext = getApplicationContext();
        BlueAllianceStatus status = new BlueAllianceStatus(appContext);
        File externalFilesDir = getFilePathForMatch();
        externalFilesDir.mkdirs();
        String path = externalFilesDir.getAbsolutePath();
        File[] files = getFilePathsForMatch();
        MatchResultViewModel matchResultViewModel = new MatchResultViewModel(getApplication());
        File file = new File(externalFilesDir, fileName);

        matchResultViewModel.getMatchResultsByEvent(status.getEventKey()).observe(this, mr -> {
            try (FileOutputStream outputStream = new FileOutputStream(file)) {
                Gson gson = new Gson();
                String jsonString = gson.toJson(mr);

                String s = jsonString;
                outputStream.write(jsonString.getBytes());
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        });
    }

    public void exportTableauResults(String fileName) throws RuntimeException {
        Context appContext = getApplicationContext();
        BlueAllianceStatus status = new BlueAllianceStatus(appContext);
        File externalFilesDir = getFilePathForMatch();
        externalFilesDir.mkdirs();
        String path = externalFilesDir.getAbsolutePath();
        File[] files = getFilePathsForMatch();
        MatchResultViewModel matchResultViewModel = new MatchResultViewModel(getApplication());
        File file = new File(externalFilesDir, fileName);

        matchResultViewModel.getMatchResultsWithTeamMatchByEvent(status.getEventKey()).observe(this, matchResults -> {

            try (FileOutputStream outputStream = new FileOutputStream(file)) {
                String header = "Event_Key,Match_Key,Team_Key,Match_Number,Team_Number"
                        + ",AutoNotUsedFlag1 ,AutoNotUsedFlag2, AutoLowClimb, AutoNotUsedFlag4, AutoNotUsedFlag5"
                        + ",AutoActiveFuel, AutoMissedFuel, AutoPassing, AutoHumanFuel, AutoNotUsedInt10, AutoNotUsedInt11"
                        + ",TeleOpActiveFuel, TeleOpMissedFuel,TeleOpPassing, TeleOpHumanFuel, TeleOpNotUsedInt10,TeleOpNotUsedInt11,TeleOpNotUsedInt12"
                        + ",EndHighClimb,EndMidClimb,EndLowClimb,EndNotUsedFlag4, EndNotUsedFlag5"
                        + ",DefensesCount"
                        + ",Match_Result_Key"
                        + ", Contribution"
                        + ", AdditionalNotes\n";
                outputStream.write(header.getBytes());
                int timesRan = 0;
                for (MatchResultWithTeamMatch matchResultWithTeamMatch : matchResults) {
                    timesRan++;
                    MatchResult mr = matchResultWithTeamMatch.matchResult;
                    Match m = matchResultWithTeamMatch.match;
                    Team t = matchResultWithTeamMatch.team;

                    List<String> dataForFile = new ArrayList<>();
                    dataForFile.add(mr.getEventKey());
                    dataForFile.add(mr.getMatchKey());
                    dataForFile.add(mr.getTeamKey());
                    dataForFile.add(String.valueOf(m.getMatchNumber()));
                    dataForFile.add(mr.getTeamKey().substring(3));

                    dataForFile.add(String.valueOf(mr.getAutoFlag1()));
                    dataForFile.add(String.valueOf(mr.getAutoFlag2()));
                    dataForFile.add(String.valueOf(mr.getAutoFlag3()));
                    dataForFile.add(String.valueOf(mr.getAutoFlag4()));
                    dataForFile.add(String.valueOf(mr.getAutoFlag5()));

                    dataForFile.add(String.valueOf(mr.getAutoInt6()));
                    dataForFile.add(String.valueOf(mr.getAutoInt7()));
                    dataForFile.add(String.valueOf(mr.getAutoInt8()));
                    dataForFile.add(String.valueOf(mr.getAutoInt9()));
                    dataForFile.add(String.valueOf(mr.getAutoInt10()));
                    dataForFile.add(String.valueOf(mr.getAutoInt11()));

                    dataForFile.add(String.valueOf(mr.getTeleOpInt6()));
                    dataForFile.add(String.valueOf(mr.getTeleOpInt7()));
                    dataForFile.add(String.valueOf(mr.getTeleOpInt8()));
                    dataForFile.add(String.valueOf(mr.getTeleOpInt9()));
                    dataForFile.add(String.valueOf(mr.getTeleOpInt10()));
                    dataForFile.add(String.valueOf(mr.getTeleOpInt11()));
                    dataForFile.add(String.valueOf(mr.getTeleOpInt12()));


                    dataForFile.add(String.valueOf(mr.getEndFlag1()));
                    dataForFile.add(String.valueOf(mr.getEndFlag2()));
                    dataForFile.add(String.valueOf(mr.getEndFlag3()));
                    dataForFile.add(String.valueOf(mr.getEndFlag4()));
                    dataForFile.add(String.valueOf(mr.getEndFlag5()));

                    dataForFile.add(String.valueOf(mr.getDefenseCount()));
                    dataForFile.add(mr.getMatchResultKey());
                    dataForFile.add(String.valueOf(mr.getContribution()));
                    dataForFile.add(StringEscapeUtils.escapeCsv(
                            mr.getAdditionalNotes()
                                    .replaceAll(",", "_")
                                    .replaceAll("\"", StringUtils.EMPTY)
                                    .replaceAll("\n", StringUtils.EMPTY)
                                    .replaceAll("'", StringUtils.EMPTY)
                    ));

                    String outputString = dataForFile.stream().collect(Collectors.joining(",")) + "\n";
                    outputStream.write(outputString.getBytes());
                }
                outputStream.close();
            } catch (FileNotFoundException e) {
                throw new RuntimeException(e);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }

        });
    }

    public void setupExportCSVButton() {
        exportCaptainsMatchResultsButton.setOnClickListener((view) -> {
            try {
                exportMatchResults("matchResultsCaptain.json");
                Toast.makeText(this, "export Matches: ", Toast.LENGTH_LONG).show();
            } catch (RuntimeException e) {
                String message = e.getLocalizedMessage();
                Toast.makeText(this, "export Matches error: " + message, Toast.LENGTH_LONG).show();
            }
        });
        exportRedOneMatchResultsButton.setOnClickListener((view) -> {
            try {
                exportMatchResults("matchResultsRedOne.json");
                Toast.makeText(this, "export Matches: ", Toast.LENGTH_LONG).show();
            } catch (RuntimeException e) {
                String message = e.getLocalizedMessage();
                Toast.makeText(this, "export Matches error: " + message, Toast.LENGTH_LONG).show();
            }
        });
        exportRedTwoMatchResultsButton.setOnClickListener((view) -> {
            try {
                exportMatchResults("matchResultsRedTwo.json");
                Toast.makeText(this, "export Matches: ", Toast.LENGTH_LONG).show();

            } catch (RuntimeException e) {
                String message = e.getLocalizedMessage();
                Toast.makeText(this, "export Matches error: " + message, Toast.LENGTH_LONG).show();
            }
        });
        exportRedThreeMatchResultsButton.setOnClickListener((view) -> {
            try {
                exportMatchResults("matchResultsRedThree.json");
                Toast.makeText(this, "export Matches: ", Toast.LENGTH_LONG).show();
            } catch (RuntimeException e) {
                String message = e.getLocalizedMessage();
                Toast.makeText(this, "export Matches error: " + message, Toast.LENGTH_LONG).show();
            }
        });
        exportBlueOneMatchResultsButton.setOnClickListener((view) -> {
            try {
                exportMatchResults("matchResultsBlueOne.json");
                Toast.makeText(this, "export Matches: ", Toast.LENGTH_LONG).show();
            } catch (RuntimeException e) {
                String message = e.getLocalizedMessage();
                Toast.makeText(this, "export Matches error: " + message, Toast.LENGTH_LONG).show();
            }
        });
        exportBlueTwoMatchResultsButton.setOnClickListener((view) -> {
            try {
                exportMatchResults("matchResultsBlueTwo.json");
                Toast.makeText(this, "export Matches: ", Toast.LENGTH_LONG).show();
            } catch (RuntimeException e) {
                String message = e.getLocalizedMessage();
                Toast.makeText(this, "export Matches error: " + message, Toast.LENGTH_LONG).show();
            }
        });
        exportBlueThreeMatchResultsButton.setOnClickListener((view) -> {
            try {
                exportMatchResults("matchResultsBlueThree.json");
                Toast.makeText(this, "export Matches: ", Toast.LENGTH_LONG).show();
            } catch (RuntimeException e) {
                String message = e.getLocalizedMessage();
                Toast.makeText(this, "export Matches error: " + message, Toast.LENGTH_LONG).show();
            }
        });
    }

    public void exportPitScoutResults() {
        exportPitScoutResultsButton.setOnClickListener((view) -> {
            Context appContext = getApplicationContext();
            BlueAllianceStatus status = new BlueAllianceStatus(appContext);
            File externalFilesDir = getFilePathForPitScout();
            externalFilesDir.mkdirs();
            String path = externalFilesDir.getAbsolutePath();
            File[] files = getFilePathsForPitScout();
            PitScoutViewModel pitScoutViewModel = new PitScoutViewModel(getApplication());

            String fileName = "PitScout_Data.html";
            File file = new File(externalFilesDir, fileName);


            String strBegin = "<!DOCTYPE html>" +
                    "<html>" +
                    "<head>" +
                    "<link type=\"text/css\" rel=\"stylesheet\" href=\"css/materialize.min.css\" media=\"screen,projection\"/>" +
                    "<link type=\"text/css\" rel=\"stylesheet\" href=\"css/pitscout.css\"/>" +
                    "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1,0\"/>" +
                    "</head>" +
                    "<body>" +
                    "<h1> Pit Scout </h1>";
            String strEnd = "<script type=\"text/javascript\" src=\"js/materialize.min.js\"></script>" +
                    "</body>" +
                    "</html>";
            if (!file.exists()) {
                try {
                    file.createNewFile();
                } catch (IOException e) {
                    Log.e("In Catch for Creating File", "Exception trying to export pitscout data", e);
                    String message = e.getLocalizedMessage();
                    Toast.makeText(this, "export Pit Scout error: " + message, Toast.LENGTH_LONG).show();
                    throw new RuntimeException(e);
                }
            }
            pitScoutViewModel.getPitScoutByEvent(status.getEventKey()).observe(this, pitScoutResults -> {
                try {
                    FileWriter fw = new FileWriter(file.getAbsoluteFile());
                    BufferedWriter bw = new BufferedWriter(fw);
                    StringBuilder content = new StringBuilder(strBegin);
                    content.append("<div class=teamlinks>");
                    for (PitScout ps : pitScoutResults) {
                        content.append("<a href=\"#" + ps.getTeamKey().substring(3) + "\">" + ps.getTeamKey().substring(3) + " </a>");
                    }
                    content.append("</div>");


                    for (PitScout ps : pitScoutResults) {
                        content.append("<a href=\"#" + ps.getTeamKey().substring(3) + " \"><h2 id=" + ps.getTeamKey().substring(3) + " class=team> Team " + ps.getTeamKey().substring(3) + "</h2> </a>")

                                .append("<h3 class=tab>Robot</h3>")
                                .append("<ol>")
                                .append("<li>")
                                .append("<p class=question>What drive train do you have?</p>")
                                .append("<p class=answer>").append(ps.getRobotDriveTrain()).append("</p>")
                                .append("</li>")
                                .append("<li>")
                                .append("<p class=question>Can you go over the hump?</p>")
                                .append("<p class=answer>").append(ps.getTraversesHump()).append("</p>")
                                .append("</li>")
                                .append("<li>")
                                .append("<p class=question>Can you go under the trench?</p>")
                                .append("<p class=answer>").append(ps.getUnderTrench()).append("</p>")
                                .append("</li>")
                                .append("<li>")
                                .append("<p class=question>What is your shooter type?</p>")
                                .append("<p class=answer>").append(ps.getShooterType()).append("</p>")
                                .append("</li>")
                                .append("<li>")
                                .append("<p class=question>What is your robot size?</p>")
                                .append("<p class=answer>").append(ps.getRobotSize()).append("</p>")
                                .append("</li>")
                                .append("<li>")
                                .append("<p class=question>What is your intake size?</p>")
                                .append("<p class=answer>").append(ps.getIntakeSize()).append("</p>")
                                .append("</li>")
                                .append("<li>")
                                .append("<p class=question>Does over bumper intake?</p>")
                                .append("<p class=answer>").append(ps.getIntakeType() == 0).append("</p>")
                                .append("</li>")
                                .append("<li>")
                                .append("<p class=question>Does passthrough bumper intake?</p>")
                                .append("<p class=answer>").append(ps.getIntakeType() == 1).append("</p>")
                                .append("</li>")
                                .append("<li>")
                                .append("<p class=question>What is their maximum fuel capacity?</p>")
                                .append("<p class=answer>").append(ps.getFuelCapacity()).append("</p>")
                                .append("</li>")
                                .append("<li>")
                                .append("<p class=question>Can they obtain fuel from the ground?</p>")
                                .append("<p class=answer>").append(ps.getGroundFuel()).append("</p>")
                                .append("</li>")
                                .append("<li>")
                                .append("<p class=question>Can they obtain fuel from the Human Player Station?</p>")
                                .append("<p class=answer>").append(ps.getHumanFuel()).append("</p>")
                                .append("</li>")
                                .append("<li>")
                                .append("<p class=question>How accurate is your human player?</p>")
                                .append("<p class=answer>").append(StringUtils.defaultIfBlank(ps.getHumanAccuracy(), StringUtils.EMPTY)).append("</p>")
                                .append("</li>")
                                .append("<li>")
                                .append("<p class=question>Additional Notes?</p>")
                                .append("<p class=answer>").append(StringUtils.defaultIfBlank(ps.getAdditionalNotes(), StringUtils.EMPTY)).append("</p>")
                                .append("</li>")

                                .append("</ol>")


                                .append("<h3 class=tab>Auto</h3>")
                                .append("<ol>")
                                .append("<li>")
                                .append("<p class=question>Does your team perform autonomous?</p>")
                                .append("<p class=answer>").append(ps.getHasAutonomous()).append("</p>")
                                .append("</li>")
                                .append("<li>")
                                .append("<p class=question>Would you like help creating one?</p>")
                                .append("<p class=answer>").append(ps.getHelpCreatingAuto()).append("</p>")
                                .append("</li>");

                        String codingLanguage = ps.getCodingLanguage();
                        if (!StringUtils.isBlank(codingLanguage)) {
                            content.append("<li>")
                                    .append("<p class=question>What programming language do you use?</p>")
                                    .append("<p class=answer>").append(codingLanguage).append("</p>")
                                    .append("</li>");
                        }

                        content.append("<li>")
                                .append("<p class=question>How many points do you score in autonomous?</p>")
                                .append("<p class=answer>").append(ps.getAutoFuelScored()).append("</p>")
                                .append("</li>")
                                .append("<li>")
                                .append("<p class=question>Can you hang?</p>")
                                .append("<p class=answer>").append(ps.getAutoHang()).append("</p>")
                                .append("</li>")
                                .append("<li>")
                                .append("<p class=question>Where do you hang?</p>")
                                .append("<p class=answer>").append(ps.getAutoWhereHang()).append("</p>")
                                .append("</li>")
                                .append("<li>")
                                .append("<p class=question>How do you hang?</p>")
                                .append("<p class=answer>").append(ps.getAutoHowHang()).append("</p>")
                                .append("</li>")
                                .append("<li>")
                                .append("<p class=question>Do you go over the center line?</p>")
                                .append("<p class=answer>").append(ps.getAutoCenterLine()).append("</p>")
                                .append("</li>")
                                .append("</ol>")

                                .append("<h3 class=tab>TeleOp</h3>")
                                .append("<ol>")
                                .append("<li>")
                                .append("<p class=question>Can you pass?</p>")
                                .append("<p class=answer>").append(ps.getTeleOpCanPass()).append("</p>")
                                .append("</li>")
                                .append("<li>")
                                .append("<p class=question>Do you prefer scoring?</p>")
                                .append("<p class=answer>").append(ps.getRolePreference() == 0).append("</p>")
                                .append("</li>")
                                .append("<li>")
                                .append("<p class=question>Do you prefer passing?</p>")
                                .append("<p class=answer>").append(ps.getRolePreference() == 1).append("</p>")
                                .append("</li>")
                                .append("<li>")
                                .append("<p class=question>Do you prefer neither?</p>")
                                .append("<p class=answer>").append(ps.getRolePreference() == 3).append("</p>")
                                .append("</li>")
                                .append("<li>")
                                .append("<p class=question>Do you have experience playing defense?</p>")
                                .append("<p class=answer>").append(ps.getDefenseExperience()).append("</p>")
                                .append("</li>")
                                .append("<li>")
                                .append("<p class=question>How long does it take you to fill your robot?</p>")
                                .append("<p class=answer>").append(ps.getFuelPerSecondIngest()).append("</p>")
                                .append("</li>")
                                .append("<li>")
                                .append("<p class=question>How long does it take you to empty your robot?</p>")
                                .append("<p class=answer>").append(ps.getFuelPerSecondShoot()).append("</p>")
                                .append("</li>")
                                .append("<li>")
                                .append("<p class=question>Do you shoot while moving?</p>")
                                .append("<p class=answer>").append(ps.getHowShoot() == 0).append("</p>")
                                .append("</li>")
                                .append("<li>")
                                .append("<p class=question>Do you shoot while staying still?</p>")
                                .append("<p class=answer>").append(ps.getHowShoot() == 1).append("</p>")
                                .append("</li>")
                                .append("<li>")
                                .append("<p class=question>What is your shooting position?</p>")
                                .append("<p class=answer>").append(StringUtils.defaultIfBlank(ps.getTeleOpPosition(), StringUtils.EMPTY)).append("</p>")
                                .append("</li>")
                                .append("</ol>")


                                .append("<h3 class=tab>Endgame</h3>")
                                .append("<ol>")
                                .append("<li>")
                                .append("<p class=question>Can you hang?</p>")
                                .append("<p class=answer>").append(ps.getEndHang()).append("</p>")
                                .append("</li>")
                                .append("<li>")
                                .append("<p class=question>How many seconds does it take you to hang?</p>")
                                .append("<p class=answer>").append(ps.getHangTime()).append("</p>")
                                .append("</li>")
                                .append("<li>")
                                .append("<p class=question>Where do you hang?</p>")
                                .append("<p class=answer>").append(StringUtils.defaultIfBlank(ps.getEndWhereHang(), StringUtils.EMPTY)).append("</p>")
                                .append("</li>")
                                .append("<li>")
                                .append("<p class=question>How do you hang?</p>")
                                .append("<p class=answer>").append(StringUtils.defaultIfBlank(ps.getEndHowHang(), StringUtils.EMPTY)).append("</p>")
                                .append("</li>")
                                .append("<li>")
                                .append("<p class=question>Can you hang high?</p>")
                                .append("<p class=answer>").append(ps.getEndHighClimb()).append("</p>")
                                .append("</li>")
                                .append("<li>")
                                .append("<p class=question>Can you hang mid?</p>")
                                .append("<p class=answer>").append(ps.getEndMidClimb()).append("</p>")
                                .append("</li>")
                                .append("<li>")
                                .append("<p class=question>Can you hang low?</p>")
                                .append("<p class=answer>").append(ps.getEndLowClimb()).append("</p>")
                                .append("</li>")

                                .append("</ol>");

                        content.append("<a class=totop href=\"#\">Go to top</a>");


                        //outputStream.write(" ");
                    }
                    content.append(strEnd);
                    bw.write(content.toString());
                    bw.close();
                    // outputStream.close();
                    Toast.makeText(this, "export Pit Scout: ", Toast.LENGTH_LONG).show();
                } catch (Exception e) {
                    Log.e("In Catch for Pit Scout", "Exception trying to export pitscout data", e);
                    String message = e.getLocalizedMessage();
                    Toast.makeText(this, "export Pit Scout error: " + message, Toast.LENGTH_LONG).show();
                }
            });
        });
    }

    @RequiresApi(api = Build.VERSION_CODES.O)
    public void importCSVMatches() throws IOException {
        Gson gson = new Gson();
        Type listType = new TypeToken<List<MatchResult>>() {}.getType();

        File importPath = getImportPath();
        String[] filePaths = {"matchResultsRedOne.json", "matchResultsRedTwo.json", "matchResultsRedThree.json", "matchResultsBlueOne.json", "matchResultsBlueTwo.json", "matchResultsBlueThree.json", "matchResultsCaptain.json"};
        for (String filename : filePaths) {
            File newFile = new File(importPath.getAbsolutePath().concat("/" + filename));
            if (!newFile.exists()) {
                continue;
            };

            String jsonString = new String(Files.readAllBytes(newFile.toPath()));
            List<MatchResult> matchResults = gson.fromJson(jsonString, listType);
            for( MatchResult matchResult : matchResults ) {
                matchResultViewModel.upsert(matchResult);
            }
        }
    }

    @RequiresApi(api = Build.VERSION_CODES.O)
    public void setupCSVImportButton() {
        importCSVMatchButton.setOnClickListener(v -> {
            try {
                importCSVMatches();
                Log.i("under setupCSVImportButton", "imported match results");
                Toast.makeText(this, "imported matches", Toast.LENGTH_LONG).show();
            } catch (Exception E) {
                E.printStackTrace();
            }
        });
    }

    public File getImportPath() {
        ContextWrapper cw = new ContextWrapper(getApplicationContext());
        return FileUtilities.ensureDirectory(cw, "transfer");
    }

    private File[] getFilePathsForMatch() {
        return getFilePathForMatch().listFiles();
    }

    private File getFilePathForMatch() {
        ContextWrapper cw = new ContextWrapper(getApplicationContext());
        return FileUtilities.ensureDirectory(cw, "transfer");
    }

    private File[] getFilePathsForPitScout() {
        return getFilePathForPitScout().listFiles();
    }

    private File getFilePathForPitScout() {
        ContextWrapper cw = new ContextWrapper(getApplicationContext());
        return FileUtilities.ensureDirectory(cw, "pitscout_data");
    }
}