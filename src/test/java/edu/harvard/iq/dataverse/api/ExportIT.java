package edu.harvard.iq.dataverse.api;

import static edu.harvard.iq.dataverse.api.ApiConstants.DS_VERSION_DRAFT;
import edu.harvard.iq.dataverse.util.json.JsonUtil;
import io.restassured.RestAssured;
import io.restassured.response.Response;
import static jakarta.ws.rs.core.Response.Status.CREATED;
import static jakarta.ws.rs.core.Response.Status.OK;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItems;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * This test class has not been added to the API test suite at
 * tests/integration-tests.txt because it relies on customMORU.tsv which is not
 * loaded out of the box.
 *
 * setUpClass loads src/test/resources/tsv/customMORU.tsv if the server doesn't
 * already have the customMORU block. After that first load, update Solr so
 * the new fields can be indexed. Be advised that
 * there are other places in the API test suite that make assertions on the
 * number of metadata blocks.
 */
public class ExportIT {

    private static String apiTokenSuperuser;

    @BeforeAll
    public static void setUpClass() {
        RestAssured.baseURI = UtilIT.getRestAssuredBaseUri();

        Response createUser = UtilIT.createRandomUser();
        createUser.then().assertThat().statusCode(OK.getStatusCode());
        String usernameSuperuser = UtilIT.getUsernameFromResponse(createUser);
        apiTokenSuperuser = UtilIT.getApiTokenFromResponse(createUser);
        UtilIT.setSuperuserStatus(usernameSuperuser, true).then().assertThat().statusCode(OK.getStatusCode());

        byte[] moruTsv = null;
        try {
            moruTsv = Files.readAllBytes(Paths.get("src/test/resources/tsv/customMORU.tsv"));
        } catch (IOException e) {
        }

        // Load the block only if the server doesn't already have it. See
        // warnings above. After the first load, don't forget to update Solr.
        boolean loadMoruTsv = UtilIT.getMetadataBlock("customMORU").getStatusCode() != OK.getStatusCode();
        if (loadMoruTsv) {
            Response response = UtilIT.loadMetadataBlock(apiTokenSuperuser, moruTsv);
            response.prettyPrint();
            assertEquals(200, response.getStatusCode());
            response.then().assertThat().statusCode(OK.getStatusCode());
        }
    }

    @Test
    public void testCreateMoruDataset() {
        Response createCollection = UtilIT.createRandomDataverse(apiTokenSuperuser);
        createCollection.prettyPrint();
        createCollection.then().assertThat().statusCode(CREATED.getStatusCode());
        String collectionAlias = UtilIT.getAliasFromResponse(createCollection);

        Response setMetadataBlocks = UtilIT.setMetadataBlocks(collectionAlias,
                JsonUtil.createArrayBuilder()
                        .add("citation")
                        .add("geospatial")
                        .add("socialscience")
                        .add("biomedical")
                        .add("customMORU"),
                apiTokenSuperuser);
        setMetadataBlocks.prettyPrint();
        setMetadataBlocks.then().assertThat().statusCode(OK.getStatusCode());

        Response createDataset = UtilIT.createDatasetViaNativeApi(collectionAlias,
                "src/test/resources/json/dataset-moru.json", apiTokenSuperuser);
        createDataset.prettyPrint();
        createDataset.then().assertThat().statusCode(CREATED.getStatusCode());
        String datasetPid = UtilIT.getDatasetPersistentIdFromResponse(createDataset);

        Response exportDraftNativeJson = UtilIT.exportDataset(datasetPid, "dataverse_json", false, DS_VERSION_DRAFT, apiTokenSuperuser);
        exportDraftNativeJson.prettyPrint();
        String moru = "datasetVersion.metadataBlocks.customMORU.";
        String moruField = moru + "fields.find { it.typeName == '%s' }.";
        exportDraftNativeJson.then().assertThat()
                .statusCode(OK.getStatusCode())
                .body("datasetVersion.metadataBlocks.keySet()",
                        hasItems("citation", "geospatial", "customMORU", "socialscience", "biomedical"))
                .body(moru + "displayName", equalTo("MORU Metadata"))
                .body(moru + "fields.size()", equalTo(5));
    }

}
