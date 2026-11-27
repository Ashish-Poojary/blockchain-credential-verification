<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@page import="java.util.List"%>
<%@page import="com.studentcertificate.service.BlockchainService"%>
<!DOCTYPE HTML>
<html>
<head>
<link rel="icon" type="image/png" href="images/favicon.png">
    <meta charset="utf-8">
    <meta http-equiv="X-UA-Compatible" content="IE=edge">
    <title>Blockchain Information</title>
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
        .blockchain-container {
            max-width: 1200px;
            margin: 20px auto;
            padding: 20px;
            background-color: #ffffff;
            border: 1px solid #ddd;
            border-radius: 5px;
        }
        .block-info {
            background-color: #f8f9fa;
            border: 1px solid #ddd;
            padding: 15px;
            margin: 15px 0;
            border-radius: 5px;
        }
        .block-header {
            background-color: #007bff;
            color: white;
            padding: 10px;
            margin: -15px -15px 15px -15px;
            border-radius: 5px 5px 0 0;
            font-weight: bold;
        }
        .block-details {
            display: grid;
            grid-template-columns: 1fr 1fr;
            gap: 15px;
        }
        .detail-item {
            background-color: white;
            padding: 10px;
            border-radius: 3px;
            border: 1px solid #ddd;
        }
        .detail-label {
            font-weight: bold;
            color: #555;
            font-size: 12px;
            text-transform: uppercase;
        }
        .detail-value {
            font-family: 'Courier New', monospace;
            font-size: 14px;
            word-break: break-all;
            margin-top: 5px;
        }
        .chain-status {
            background-color: #28a745;
            color: white;
            padding: 10px;
            border-radius: 5px;
            text-align: center;
            margin: 20px 0;
        }
        .chain-status.invalid {
            background-color: #dc3545;
        }
    </style>
</head>

<body>
<div class="gtco-loader"></div>

<div id="page">
    <div class="page-title">
        <h3>Blockchain Information & Chain Integrity</h3>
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
                        <li><a href="viewhash.jsp">View Hash</a></li>
                        <li class="active"><a href="blockchaininfo.jsp">Blockchain Info</a></li>
                        <li><a href="logout.jsp">Logout</a></li>
                    </ul>
                </div>
            </div>
        </div>
    </nav>

    <div class="blockchain-container">
        <div style="text-align: center; margin-bottom: 20px;">
            <form action="${pageContext.request.contextPath}/blockchain/verify" method="post" style="display:inline-block;">
                <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
                <input type="hidden" name="returnTo" value="blockchaininfo"/>
                <button type="submit" class="btn btn-primary" style="padding: 10px 24px; font-weight: bold;">
                    Verify Chain Integrity
                </button>
            </form>
        </div>

        <%
        BlockchainService.ChainValidationResult chainValidation =
                (BlockchainService.ChainValidationResult) request.getAttribute("chainValidation");
        if (chainValidation != null) {
            if (chainValidation.valid()) {
        %>
            <div class="chain-status">
                <strong>✓ Blockchain Chain Integrity: VALID</strong><br>
                <small><%= chainValidation.message() %></small>
            </div>
        <%
            } else {
        %>
            <div class="chain-status invalid">
                <strong>✗ Blockchain Chain Integrity: INVALID / TAMPERED</strong><br>
                <small><%= chainValidation.message() %></small>
            </div>
        <%
            }
        }

        @SuppressWarnings("unchecked")
        List<BlockchainService.Block> blocks = (List<BlockchainService.Block>) request.getAttribute("blocks");
        if (blocks == null || blocks.isEmpty()) {
            out.println("<h3 style='text-align: center; color: #666;'>NO BLOCKCHAIN DATA FOUND YET.</h3>");
        } else {
            for (int i = 0; i < blocks.size(); i++) {
                BlockchainService.Block block = blocks.get(i);
                String usn = block.getUsn() == null ? "" : block.getUsn();
                String chash = block.getChash() == null ? "" : block.getChash();
                String prevHash = block.getPreviousHash() == null ? "" : block.getPreviousHash();
                String blockHash = block.getHash() == null ? "" : block.getHash();
                String uploadDate = BlockchainService.formatTimestamp(block.getTimestamp());
        %>
            <div class="block-info">
                <div class="block-header">
                    Block #<%= (i + 1) %> - <%= usn %>
                </div>
                <div class="block-details">
                    <div class="detail-item">
                        <div class="detail-label">Student USN</div>
                        <div class="detail-value"><%= usn %></div>
                    </div>
                    <div class="detail-item">
                        <div class="detail-label">Upload Date</div>
                        <div class="detail-value"><%= uploadDate %></div>
                    </div>
                    <div class="detail-item">
                        <div class="detail-label">Certificate Hash</div>
                        <div class="detail-value"><%= chash %></div>
                    </div>
                    <div class="detail-item">
                        <div class="detail-label">Previous Block Hash</div>
                        <div class="detail-value"><%= prevHash %></div>
                    </div>
                    <div class="detail-item">
                        <div class="detail-label">Block Hash</div>
                        <div class="detail-value"><%= blockHash %></div>
                    </div>
                </div>
            </div>
        <%
            }
        }
        %>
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
