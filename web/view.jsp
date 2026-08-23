<%@ page import="java.io.*,java.nio.file.*,com.studentcertificate.utils.ConfigReader" %>
<%
    String usn = request.getParameter("usn");
    String type = request.getParameter("type");
    String id = request.getParameter("id");

    if ((usn == null || usn.isBlank()) && id != null && !id.isBlank()) {
        String decoded = java.net.URLDecoder.decode(id, "UTF-8");
        File maybeFile = new File(decoded);
        String name = maybeFile.getName();
        if (name.toLowerCase().endsWith(".jpg") || name.toLowerCase().endsWith(".jpeg") || name.toLowerCase().endsWith(".png")) {
            usn = name.substring(0, name.lastIndexOf('.'));
            if (decoded.toLowerCase().contains("certificate")) {
                type = "preview";
            }
        } else {
            usn = name;
        }
    }

    if (usn == null || usn.isBlank() || usn.contains("..") || usn.contains("/") || usn.contains("\\")) {
        response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid image request");
        return;
    }

    String imagesDir = ConfigReader.getImagesPath();
    String certificatesDir = ConfigReader.getCertificatesPath();
    File imageFile;
    if ("preview".equalsIgnoreCase(type)) {
        imageFile = new File(certificatesDir, usn + ".jpg");
    } else {
        imageFile = new File(imagesDir, usn + ".jpg");
        if (!imageFile.isFile()) {
            imageFile = new File(certificatesDir, usn + ".jpg");
        }
    }

    if (!imageFile.isFile()) {
        response.sendError(HttpServletResponse.SC_NOT_FOUND, "Image not found");
        return;
    }

    Path allowedPhoto = Paths.get(imagesDir).toAbsolutePath().normalize();
    Path allowedPreview = Paths.get(certificatesDir).toAbsolutePath().normalize();
    Path requested = imageFile.toPath().toAbsolutePath().normalize();
    if (!requested.startsWith(allowedPhoto) && !requested.startsWith(allowedPreview)) {
        response.sendError(HttpServletResponse.SC_FORBIDDEN, "Invalid image path");
        return;
    }

    response.setContentType("image/jpeg");
    response.setHeader("Content-Disposition", "inline; filename=\"" + imageFile.getName() + "\"");
    try (InputStream in = new FileInputStream(imageFile); OutputStream outStream = response.getOutputStream()) {
        in.transferTo(outStream);
        outStream.flush();
    }
%>
