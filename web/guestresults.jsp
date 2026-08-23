<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@page import="java.util.*"%>
<%@page import="java.text.SimpleDateFormat"%>
<%@page import="security.CertificateModificationDetector.ModificationAnalysisResult"%>
<!DOCTYPE HTML>
<html>
<head>
<link rel="icon" type="image/png" href="images/favicon.png">
    <meta charset="utf-8">
    <meta http-equiv="X-UA-Compatible" content="IE=edge">
    <title>Guest Certificate Verification Results</title>
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <link href="https://fonts.googleapis.com/css?family=Merriweather:300,400|Montserrat:400,700" rel="stylesheet">
    <link rel="stylesheet" href="css/animate.css">
    <link rel="stylesheet" href="css/icomoon.css">
    <link rel="stylesheet" href="css/themify-icons.css">
    <link rel="stylesheet" href="css/bootstrap.css">
    <link rel="stylesheet" href="css/owl.carousel.min.css">
    <link rel="stylesheet" href="css/owl.theme.default.min.css">
    <link rel="stylesheet" href="css/style.css">
    <script src="js/modernizr-2.6.2.min.js"></script>
    
    <style>
        body {
            background-color: #f4f8fb;
            font-family: 'Montserrat', sans-serif;
        }
        .gtco-nav {
            border: 1px solid #ccc;
            border-radius: 5px;
            background-color: #f8f9fa;
            padding: 10px 0;
            margin-bottom: 20px;
        }
        .menu-1 ul {
            list-style: none;
            margin: 0;
            padding: 0;
            display: flex;
            justify-content: flex-end;
        }
        .menu-1 ul li {
            display: inline-block;
            margin-right: 15px;
        }
        .menu-1 ul li a {
            text-decoration: none;
            font-size: 16px;
            color: #333;
            font-weight: bold;
        }
        .menu-1 ul li a:hover {
            color: #007bff;
        }
        .page-title {
            text-align: center;
            margin-top: 20px;
            font-size: 24px;
            font-weight: bold;
            color: #333333;
        }
        .results-container {
            max-width: 1000px;
            margin: 20px auto;
            padding: 20px;
            background-color: #ffffff;
            border: 1px solid #ddd;
            border-radius: 5px;
            box-shadow: 0 4px 6px rgba(0, 0, 0, 0.1);
        }
        
        /* Authentic Certificate Styles */
        .authentic-alert {
            background-color: #d4edda;
            border: 1px solid #c3e6cb;
            color: #155724;
            padding: 20px;
            border-radius: 8px;
            margin: 20px 0;
            text-align: center;
        }
        .authentic-title {
            font-size: 24px;
            font-weight: bold;
            margin-bottom: 15px;
            color: #155724;
        }
        .certificate-preview {
            background-color: #f8f9fa;
            padding: 30px;
            border-radius: 8px;
            margin: 20px 0;
            text-align: center;
            border: 2px solid #28a745;
        }
        .preview-title {
            font-size: 20px;
            font-weight: bold;
            margin-bottom: 20px;
            color: #28a745;
        }
        .certificate-image {
            max-width: 300px;
            max-height: 300px;
            border: 3px solid #28a745;
            border-radius: 8px;
            box-shadow: 0 4px 8px rgba(0, 0, 0, 0.2);
        }
        .download-link {
            display: inline-block;
            background-color: #28a745;
            color: white;
            text-decoration: none;
            padding: 12px 24px;
            border-radius: 5px;
            margin-top: 20px;
            font-weight: bold;
            transition: background-color 0.3s;
        }
        .download-link:hover {
            background-color: #218838;
            color: white;
            text-decoration: none;
        }
        
        /* Tampering Alert Styles */
        .tampering-alert {
            background-color: #f8d7da;
            border: 1px solid #f5c6cb;
            color: #721c24;
            padding: 20px;
            border-radius: 8px;
            margin: 20px 0;
            box-shadow: 0 4px 6px rgba(0, 0, 0, 0.1);
        }
        .tampering-title {
            font-size: 24px;
            font-weight: bold;
            text-align: center;
            margin-bottom: 20px;
            color: #721c24;
        }
        .tampering-message {
            text-align: center;
            font-weight: bold;
            margin: 20px 0;
            font-size: 18px;
        }
        .analysis-details {
            background-color: white;
            padding: 20px;
            border-radius: 5px;
            margin: 15px 0;
            border: 1px solid #ddd;
        }
        .analysis-grid {
            display: grid;
            grid-template-columns: 1fr 1fr;
            gap: 15px;
            margin-bottom: 20px;
        }
        .detail-box {
            background-color: #f8f9fa;
            padding: 15px;
            border-radius: 5px;
            border: 1px solid #e9ecef;
        }
        .detail-label {
            font-weight: bold;
            color: #495057;
            font-size: 12px;
            text-transform: uppercase;
            margin-bottom: 5px;
        }
        .detail-value {
            font-family: 'Courier New', monospace;
            font-size: 14px;
            color: #333;
            word-break: break-all;
        }
        .when-tampered {
            background-color: #fff3cd;
            padding: 15px;
            border-radius: 5px;
            margin: 15px 0;
            border: 1px solid #ffeaa7;
        }
        .content-similarity {
            background-color: #e9ecef;
            padding: 15px;
            border-radius: 5px;
            margin: 15px 0;
        }
        .similarity-bar {
            background-color: #dee2e6;
            border-radius: 10px;
            height: 20px;
            margin: 10px 0;
            overflow: hidden;
        }
        .similarity-fill {
            height: 100%;
            background: linear-gradient(90deg, #dc3545, #ffc107, #28a745);
            transition: width 0.3s ease;
        }
        .what-means {
            background-color: #d1ecf1;
            padding: 15px;
            border-radius: 5px;
            margin: 15px 0;
            border: 1px solid #bee5eb;
        }
        .action-buttons {
            text-align: center;
            margin-top: 20px;
        }
        .btn-print {
            background-color: #dc3545;
            color: white;
            border: none;
            padding: 12px 24px;
            border-radius: 5px;
            margin: 0 10px;
            cursor: pointer;
            font-weight: bold;
        }
        .btn-back {
            background-color: #6c757d;
            color: white;
            text-decoration: none;
            padding: 12px 24px;
            border-radius: 5px;
            margin: 0 10px;
            display: inline-block;
            font-weight: bold;
        }
        .btn-analyze {
            background-color: #007bff;
            color: white;
            text-decoration: none;
            padding: 12px 24px;
            border-radius: 5px;
            margin: 0 10px;
            display: inline-block;
            font-weight: bold;
        }
        
        /* Error Styles */
        .error-alert {
            background-color: #f8d7da;
            border: 1px solid #f5c6cb;
            color: #721c24;
            padding: 20px;
            border-radius: 8px;
            margin: 20px 0;
            text-align: center;
        }
        .gtco-loader {
            display: none !important;
        }
        .certificate-image.tampered {
            border-color: #dc3545;
        }
    </style>
</head>

<body>
<div class="gtco-loader"></div>

<div id="page">
    <div class="page-title">
        <h3>Guest Certificate Verification Results</h3>
    </div>

    <nav class="gtco-nav" role="navigation">
        <div class="gtco-container">
            <div class="row">
                <div class="col-sm-2 col-xs-12">
                    <div id="gtco-logo"><a href="index.jsp"><h5></h5></div>
                </div>
                <div class="col-xs-10 text-right menu-1">
                    <ul>
                        <li><a href="index.jsp">Home</a></li>
                        <li><a href="guest.jsp">Guest Verification</a></li>
                        <li class="active"><a href="guestresults.jsp">Results</a></li>
                        <li><a href="about.jsp">About</a></li>
                    </ul>
                </div>
            </div>
        </div>
    </nav>

    <div class="results-container">
        <%
        String status = request.getParameter("status");
        String usn = request.getParameter("usn");
        
        if ("authentic".equals(status)) {
            // Show authentic certificate
        %>
            <div class="authentic-alert">
                <div class="authentic-title">CERTIFICATE AUTHENTIC</div>
                <p style="font-size: 18px; margin: 0;">
                    This certificate is genuine and has not been modified since upload.
                </p>
            </div>
            
            <div class="certificate-preview">
                <div class="preview-title">Certificate Preview</div>
                <%
                if (usn != null) {
                    String file = usn + ".jpg";
                %>
                    <img src="<%=request.getContextPath()%>/api/preview/<%=usn%>" alt="Certificate Preview" class="certificate-image"/>
                    <br><br>
                    <a href="<%=request.getContextPath()%>/api/certificate/<%=usn%>" class="download-link">
                        Download Certificate
                    </a>
                <%
                }
                %>
            </div>
            
            <div class="action-buttons">
                <a href="guest.jsp" class="btn-analyze">Check Another Certificate</a>
                <a href="index.jsp" class="btn-back">Back to Home</a>
            </div>
            
        <% } else if ("tampered".equals(status)) {
            ModificationAnalysisResult analysis = null;
            Object analysisObj = session.getAttribute("modificationAnalysis");
            if (analysisObj instanceof ModificationAnalysisResult) {
                analysis = (ModificationAnalysisResult) analysisObj;
            }
            String submittedHash = session.getAttribute("submittedHash") == null ? "" : session.getAttribute("submittedHash").toString();
            String storedHash = session.getAttribute("storedHash") == null ? "" : session.getAttribute("storedHash").toString();
            if (analysis != null) {
                if (storedHash.isBlank() && analysis.getOriginalHash() != null) {
                    storedHash = analysis.getOriginalHash();
                }
                if (submittedHash.isBlank() && analysis.getCurrentHash() != null) {
                    submittedHash = analysis.getCurrentHash();
                }
            }
            String uploadTime = "Not available";
            try {
                com.studentcertificate.service.BlockchainService blockchainService = com.studentcertificate.service.BlockchainService.getInstance();
                if (blockchainService != null) {
                    com.studentcertificate.service.BlockchainService.Block block = blockchainService.findBlockByUsn(usn);
                    if (block != null) {
                        uploadTime = com.studentcertificate.service.BlockchainService.formatTimestamp(block.getTimestamp());
                    }
                }
            } catch (Exception ignored) {
            }
        %>
                        <div class="tampering-alert">
                            <div class="tampering-title">CERTIFICATE TAMPERING DETECTED</div>
                            <p class="tampering-message">
                                The hash you entered does not match the stored blockchain hash for this USN.
                            </p>

                            <div class="certificate-preview" style="border-color:#dc3545;">
                                <div class="preview-title" style="color:#dc3545;">Stored Certificate</div>
                                <% if (usn != null && !usn.isBlank()) { %>
                                    <a href="<%=request.getContextPath()%>/api/preview/<%=usn%>" target="_blank">
                                        <img src="<%=request.getContextPath()%>/api/preview/<%=usn%>" alt="Certificate Preview" class="certificate-image tampered"/>
                                    </a>
                                    <br><br>
                                    <a href="<%=request.getContextPath()%>/api/certificate/<%=usn%>" class="download-link" style="background-color:#dc3545;">
                                        Download Stored Certificate
                                    </a>
                                <% } %>
                            </div>
                            
                            <div class="analysis-details">
                                <h4 style="color: #dc3545; margin-bottom: 15px;">Tampering Analysis Details</h4>
                                
                                <div class="analysis-grid">
                                    <div class="detail-box">
                                        <div class="detail-label">Student USN</div>
                                        <div class="detail-value"><%= usn != null ? usn : "" %></div>
                                    </div>
                                    <div class="detail-box">
                                        <div class="detail-label">Upload Time</div>
                                        <div class="detail-value"><%= uploadTime %></div>
                                    </div>
                                    <div class="detail-box">
                                        <div class="detail-label">Stored Hash</div>
                                        <div class="detail-value"><%= storedHash.isBlank() ? "Not stored" : storedHash %></div>
                                    </div>
                                    <div class="detail-box">
                                        <div class="detail-label">Entered Hash</div>
                                        <div class="detail-value"><%= submittedHash.isBlank() ? "Not provided" : submittedHash %></div>
                                    </div>
                                </div>
                                
                                <div class="what-means">
                                    <strong>What This Means:</strong><br>
                                    <span style="color: #0c5460;">
                                        This certificate should not be trusted. The hash entered by the guest does not match
                                        the hash saved in the blockchain for this student.
                                    </span>
                                </div>
                            </div>
                            
                            <div class="action-buttons">
                                <button onclick="window.print()" class="btn-print">
                                    Print Report
                                </button>
                                <a href="guest.jsp" class="btn-analyze">
                                    Check Another Certificate
                                </a>
                                <a href="index.jsp" class="btn-back">
                                    Back to Home
                                </a>
                            </div>
                        </div>
        <% } else if ("notfound".equals(status)) { %>
            <div class="error-alert">
                <div class="error-title">Student Not Found</div>
                <p style="font-size: 18px; margin: 0;">
                    The student with USN "<%= usn != null ? usn : "Unknown" %>" was not found in the blockchain.
                </p>
                <div class="action-buttons">
                    <a href="guest.jsp" class="btn-analyze">Check Another Certificate</a>
                    <a href="index.jsp" class="btn-back">Back to Home</a>
                </div>
            </div>
        <% } else if ("filenotfound".equals(status)) { %>
            <div class="error-alert">
                <div class="error-title">Certificate File Not Found</div>
                <p style="font-size: 18px; margin: 0;">
                    The certificate file for USN "<%= usn != null ? usn : "Unknown" %>" was not found on the server.
                </p>
                <div class="action-buttons">
                    <a href="guest.jsp" class="btn-analyze">Check Another Certificate</a>
                    <a href="index.jsp" class="btn-back">Back to Home</a>
                </div>
            </div>
                 <% } else if ("error".equals(status)) { %>
                           <div class="error-alert">
                  <div class="error-title">Invalid Hash Entered</div>
                  <p style="font-size: 18px; margin: 0;">
                      The hash value you entered does not match the stored hash for USN "<%= usn != null ? usn : "Unknown" %>". 
                      Please check the hash value and try again.
                  </p>
                  <div class="action-buttons">
                      <a href="guest.jsp" class="btn-analyze">Try Again</a>
                      <a href="index.jsp" class="btn-back">Back to Home</a>
                    </div>
              </div>
        <% } else { %>
            <div class="error-alert">
                <div class="error-title">No Results Available</div>
                <p style="font-size: 18px; margin: 0;">
                    Please verify a certificate first to see the results.
                </p>
                <div class="action-buttons">
                    <a href="guest.jsp" class="btn-analyze">Check Certificate</a>
                    <a href="index.jsp" class="btn-back">Back to Home</a>
                </div>
            </div>
        <% } %>
    </div>
</div>

<div class="gototop js-top">
    <a href="#" class="js-gotop"><i class="icon-arrow-up"></i></a>
</div>

<script src="js/jquery.min.js"></script>
<script src="js/jquery.easing.1.3.js"></script>
<script src="js/bootstrap.min.js"></script>
<script src="js/jquery.waypoints.min.js"></script>
<script src="js/owl.carousel.min.js"></script>
<script src="js/main.js"></script>

</body>
</html>
