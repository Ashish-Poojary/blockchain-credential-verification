<%@ page contentType="text/html; charset=utf-8" language="java" %>
<%@page import="java.util.*"%>
<%@page import="com.studentcertificate.service.BlockchainService"%>

<!DOCTYPE HTML>
<html>
<head>
<link rel="icon" type="image/png" href="images/favicon.png">
<meta charset="utf-8">
<meta http-equiv="X-UA-Compatible" content="IE=edge">
<title>Certificate Verify</title>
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
<!--[if lt IE 9]>
<script src="js/respond.min.js"></script>
<![endif]-->
<style>
    body {
        background-color: snow;
        font-family: 'Montserrat', sans-serif;
    }
    .page-title {
        text-align: center;
        font-size: 28px;
        font-weight: bold;
        margin-top: 20px;
        color: #333;
    }
    .navbar {
        border-bottom: 2px solid #fff;
    }
    .gtco-nav {
        border: 1px solid #ccc;
        border-radius: 5px;
        background-color: #f8f9fa;
        padding: 10px 0;
        margin-bottom: 20px;
    }
    .menu-1 {
        display: flex;
        justify-content: flex-end;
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
    table {
        border-collapse: collapse;
        margin: 20px auto;
        width: 70%;
        background-color: lemonchiffon;
    }
    table, th, td {
        border: 1px solid #ccc;
    }
    th {
        background-color: khaki;
        color: black;
        text-align: center;
        padding: 10px;
    }
    td {
        text-align: center;
        padding: 10px;
        color: #333;
    }
    tr:nth-child(even) {
        background-color: #f2f2f2;
    }
    .gtco-loader {
        display: none !important;
    }
    .formhead {
        font-size: 24px;
        color: lightsalmon;
        font-weight: bold;
        margin: 20px 0;
        display: inline-block;
    }
</style>
</head>

<body>

<div class="gtco-loader"></div>

<div id="page">
    <div class="page-title">
        <h3>BlockChain Based Academic Credential Verification System</h3>
    </div>

    <nav class="gtco-nav" role="navigation">
        <div class="gtco-container">
            <div class="row">
                <div class="col-sm-2 col-xs-12">
                    <div id="gtco-logo"><a href="index.jsp"><h5></h5></div>
                </div>
                <div class="col-xs-10 text-right menu-1">
                    <ul>
                        <li><a href="adminpage.jsp">Home</a></li>
                        <li><a href="registerstudent.jsp">Register Student</a></li>
                        <li><a href="uploadcertificate.jsp">Upload Certificate</a></li>
                        <li class="active"><a href="viewhash.jsp">View Hash</a></li>
                        <li><a href="blockchaininfo.jsp">Verify Chain</a></li>
                        <li><a href="logout.jsp">Logout</a></li>
                    </ul>
                </div>
            </div>
        </div>
    </nav>

    <div align="center"><span class="formhead">VIEW HASH</span></div>

    <div align="center" style="margin: 15px 0;">
        <form action="${pageContext.request.contextPath}/blockchain/verify" method="post" style="display:inline-block;">
            <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
            <input type="hidden" name="returnTo" value="viewhash"/>
            <button type="submit" class="btn btn-primary">Verify Blockchain Integrity</button>
        </form>
        <%
            BlockchainService.ChainValidationResult chainValidation =
                    (BlockchainService.ChainValidationResult) request.getAttribute("chainValidation");
            if (chainValidation != null) {
                String statusColor = chainValidation.valid() ? "#155724" : "#721c24";
                String bgColor = chainValidation.valid() ? "#d4edda" : "#f8d7da";
                String prefix = chainValidation.valid() ? "VALID: " : "TAMPERED: ";
        %>
        <div style="margin: 12px auto; max-width: 70%; padding: 10px 16px; border-radius: 6px; background:<%=bgColor%>; color:<%=statusColor%>; font-weight:600;">
            <%= prefix %><%= chainValidation.message() %>
        </div>
        <% } %>
    </div>

    <center>
    <table width="70%" border="1" cellpadding="10" cellspacing="10">
        <tr>
            <th>USN</th>
            <th>HASH PHOTO</th>
            <th>HASH</th>
            <th>UPLOAD DATE</th>
        </tr>

        <%
        @SuppressWarnings("unchecked")
        List<BlockchainService.Block> blocks = (List<BlockchainService.Block>) request.getAttribute("blocks");
        if (blocks == null || blocks.isEmpty()) {
            out.println("<tr><td colspan='4'>NO DETAILS FOUND IN BLOCKCHAIN!</td></tr>");
        } else {
            for (BlockchainService.Block block : blocks) {
                String usn = block.getUsn() == null ? "" : block.getUsn();
                String hash = block.getChash() == null ? "" : block.getChash();
                String uploadDate = BlockchainService.formatTimestamp(block.getTimestamp());
        %>
        <tr>
            <td><%= usn %></td>
            <td><a href="<%=request.getContextPath()%>/api/preview/<%=usn%>" target="_blank" title="Click to view full certificate">
                <img src="<%=request.getContextPath()%>/api/preview/<%=usn%>" alt="Hash photo" width="90" height="90" style="object-fit: contain; background:#fff; cursor: zoom-in; border: 1px solid #ccc;" onclick="event.preventDefault(); openHashPhoto(this.src);" />
            </a></td>
            <td style="word-break: break-all;"><%= hash %></td>
            <td><%= uploadDate %></td>
        </tr>
        <%
            }
        }
        %>

    </table>
    </center>
    <div align="center">
        <% if (request.getParameter("msg") != null && "HASHSAVESUCCESS".equals(request.getParameter("msg"))) {
            out.println("<script>alert('Hash successfully saved in blockchain');</script>");
        } else if (request.getParameter("msg") != null && "RESET".equals(request.getParameter("msg"))) {
            out.println("<script>alert('All student and blockchain records have been cleared.');</script>");
        } %>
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
<div id="hashPhotoModal" onclick="this.style.display='none';" style="display:none; position:fixed; inset:0; background:rgba(0,0,0,0.75); z-index:10000; align-items:center; justify-content:center;">
    <img id="hashPhotoModalImg" alt="Certificate" style="max-width:90%; max-height:90%; background:#fff; border-radius:8px;" />
</div>
<script>
    function openHashPhoto(src) {
        var modal = document.getElementById('hashPhotoModal');
        document.getElementById('hashPhotoModalImg').src = src;
        modal.style.display = 'flex';
    }
</script>

</body>
</html>
