package com.mz800.flappy.backend;

import com.google.api.server.spi.EndpointsServlet;
import com.google.appengine.tools.development.testing.LocalDatastoreServiceTestConfig;
import com.google.appengine.tools.development.testing.LocalServiceTestHelper;
import com.google.apphosting.api.ApiProxy;
import com.googlecode.objectify.ObjectifyFilter;
import com.googlecode.objectify.ObjectifyService;

import org.eclipse.jetty.server.Server;
import org.eclipse.jetty.ee8.servlet.FilterHolder;
import org.eclipse.jetty.ee8.servlet.ServletContextHandler;
import org.eclipse.jetty.ee8.servlet.ServletHolder;

import java.io.IOException;
import java.util.Arrays;
import java.util.EnumSet;

import javax.servlet.DispatcherType;
import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;

/**
 * Runs the score server on this computer, without Google Cloud. The datastore lives in memory and starts with
 * a few players and scores.
 */
public class LocalServer {
    private static final EnumSet<DispatcherType> REQUEST = EnumSet.of(DispatcherType.REQUEST);

    private final Server server;
    private final LocalServiceTestHelper helper = new LocalServiceTestHelper(
            new LocalDatastoreServiceTestConfig().setApplyAllHighRepJobPolicy());

    public LocalServer(int port) {
        server = new Server(port);
    }

    public void start() throws Exception {
        helper.setUp();
        new OfyHelper().contextInitialized(null);
        ObjectifyService.register(TestEntity.class);

        ServletContextHandler context = new ServletContextHandler();
        context.addFilter(new FilterHolder(new ApiEnvironmentFilter(ApiProxy.getCurrentEnvironment())), "/*", REQUEST);
        context.addFilter(new FilterHolder(new ObjectifyFilter()), "/*", REQUEST);
        ServletHolder endpoints = new ServletHolder(new EndpointsServlet());
        endpoints.setInitParameter("services", SceneService.class.getName() + "," + TestCodeService.class.getName());
        context.addServlet(endpoints, "/_ah/api/*");
        server.setHandler(context);
        server.start();
    }

    public void stop() throws Exception {
        server.stop();
        helper.tearDown();
    }

    public int getPort() {
        return server.getURI().getPort();
    }

    private static void addSampleData() {
        ObjectifyService.run(() -> {
            SceneService service = new SceneService();
            for (int i = 1; i <= 12; i++) {
                service.putPlayer(TestData.player("sample" + i, "Sample " + i));
                for (int scene = 0; scene < 5; scene++) {
                    service.addRecord(TestData.record(scene, "sample" + i, 1000 + 100 * i, 1 + i % 5, i));
                }
            }
            return null;
        });
    }

    public static void main(String[] args) throws Exception {
        LocalServer localServer = new LocalServer(8080);
        localServer.start();
        if (!Arrays.asList(args).contains("--empty")) {
            addSampleData();
        }
        System.out.println("Score server listens on http://localhost:" + localServer.getPort());
        localServer.server.join();
    }

    /** The datastore API finds its environment through the current thread, so each request thread needs it set. */
    private static class ApiEnvironmentFilter implements Filter {
        private final ApiProxy.Environment environment;

        ApiEnvironmentFilter(ApiProxy.Environment environment) {
            this.environment = environment;
        }

        @Override
        public void init(FilterConfig filterConfig) {
        }

        @Override
        public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
                throws IOException, ServletException {
            ApiProxy.setEnvironmentForCurrentThread(environment);
            try {
                chain.doFilter(request, response);
            } finally {
                ApiProxy.clearEnvironmentForCurrentThread();
            }
        }

        @Override
        public void destroy() {
        }
    }
}
