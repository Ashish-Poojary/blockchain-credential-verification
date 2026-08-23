package com.studentcertificate.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.view.InternalResourceViewResolver;
import org.springframework.boot.web.embedded.tomcat.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.stream.Stream;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private static final String WEBAPP_CLASSPATH = "webapp";
    private static Path extractedWebappPath;

    @Bean
    public InternalResourceViewResolver jspViewResolver() {
        InternalResourceViewResolver resolver = new InternalResourceViewResolver();
        resolver.setPrefix("/");
        resolver.setSuffix(".jsp");
        return resolver;
    }

    @Bean
    public WebServerFactoryCustomizer<TomcatServletWebServerFactory> tomcatWebappCustomizer() {
        return factory -> factory.addContextCustomizers(context ->
                context.setDocBase(resolveWebappDirectory().toAbsolutePath().toString())
        );
    }

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addViewController("/").setViewName("forward:/index.jsp");
    }

    static Path resolveWebappDirectory() {
        if (extractedWebappPath != null && Files.isDirectory(extractedWebappPath)) {
            return extractedWebappPath;
        }

        Path projectWebDir = Paths.get("web").toAbsolutePath();
        if (Files.isDirectory(projectWebDir)) {
            extractedWebappPath = projectWebDir;
            return extractedWebappPath;
        }

        extractedWebappPath = extractWebappFromClasspath();
        return extractedWebappPath;
    }

    private static Path extractWebappFromClasspath() {
        try {
            Path tempDir = Files.createTempDirectory("studentcertificate-webapp-");
            tempDir.toFile().deleteOnExit();

            PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
            Resource[] resources = resolver.getResources("classpath:" + WEBAPP_CLASSPATH + "/**");
            for (Resource resource : resources) {
                if (!resource.isReadable()) {
                    continue;
                }

                String uri = resource.getURI().toString();
                int webappIndex = uri.indexOf("/" + WEBAPP_CLASSPATH + "/");
                if (webappIndex < 0) {
                    continue;
                }

                String relativePath = uri.substring(webappIndex + WEBAPP_CLASSPATH.length() + 2);
                if (relativePath.isBlank() || relativePath.endsWith("/")) {
                    continue;
                }

                Path targetPath = tempDir.resolve(relativePath);
                Files.createDirectories(targetPath.getParent());
                try (InputStream inputStream = resource.getInputStream()) {
                    Files.copy(inputStream, targetPath, StandardCopyOption.REPLACE_EXISTING);
                }
            }

            if (!hasWebContent(tempDir)) {
                throw new IllegalStateException("No web resources found in classpath:" + WEBAPP_CLASSPATH);
            }

            return tempDir;
        } catch (IOException e) {
            throw new IllegalStateException("Failed to extract webapp resources from classpath", e);
        }
    }

    private static boolean hasWebContent(Path directory) throws IOException {
        try (Stream<Path> paths = Files.walk(directory)) {
            return paths.anyMatch(path -> path.toString().endsWith(".jsp"));
        }
    }
}
