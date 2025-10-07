package org.example;

import org.apache.catalina.Context;
import org.apache.catalina.startup.Tomcat;

// class: starts an embedded Tomcat server and registers the RoomServlet
public class Main {

    // main method: configures and runs the Tomcat server on port 8080
    public static void main(String[] args) throws Exception {
        Tomcat tomcat = new Tomcat();
        tomcat.setPort(8080);
        tomcat.getConnector();

        Context ctx = tomcat.addContext("", System.getProperty("java.io.tmpdir"));

        Tomcat.addServlet(ctx, "roomServlet", new RoomServlet());
        ctx.addServletMappingDecoded("/room/*", "roomServlet");

        tomcat.start();
        System.out.println("Server running at http://localhost:8080/room/");
        tomcat.getServer().await();
    }
}
