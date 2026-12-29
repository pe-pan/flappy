package com.mz800.flappy.backend;

import static com.googlecode.objectify.ObjectifyService.ofy;

import com.google.api.server.spi.config.Api;
import com.google.api.server.spi.config.ApiMethod;

import javax.inject.Named;

/**
 * Keeps the number of the step that the two devices running TestActivity (module test) have reached.
 * Only LocalServer offers it, so those tests cannot run against the real score server.
 */
@Api(name = "testCodeService", version = "v1")
public class TestCodeService {

    @ApiMethod(name = "getTestCode")
    public TestEntity getTestCode(@Named("id") long id) {
        return ofy().load().type(TestEntity.class).id(id).now();
    }

    @ApiMethod(name = "putTestCode")
    public void putTestCode(TestEntity testEntity) {
        ofy().save().entity(testEntity).now();
    }
}
