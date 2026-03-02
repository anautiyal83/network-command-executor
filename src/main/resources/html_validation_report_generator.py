import json
from datetime import datetime
import argparse
import os
from pathlib import Path
import sys

def get_head(report_title = "Machine-Generated Analysis Report"):
    header_part1 = r'''<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">'''

    head_title = f"<title>{report_title}</title>"

    header_part2 = r'''    <style>
        :root {
            --success-color: #10b981;
            --warning-color: #f59e0b;
            --error-color: #ef4444;
            --primary-color: #3b82f6;
            --text-primary: #1f2937;
            --text-secondary: #6b7280;
            --bg-light: #f9fafb;
            --bg-white: #ffffff;
            --border-color: #e5e7eb;
            --shadow: 0 1px 3px 0 rgba(0, 0, 0, 0.1), 0 1px 2px 0 rgba(0, 0, 0, 0.06);
            --shadow-lg: 0 10px 15px -3px rgba(0, 0, 0, 0.1), 0 4px 6px -2px rgba(0, 0, 0, 0.05);
        }

        * {
            margin: 0;
            padding: 0;
            box-sizing: border-box;
        }

        body {
            font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
            background-color: var(--bg-light);
            color: var(--text-primary);
            line-height: 1.6;
        }

        .container {
            width: 90%;
            margin: 0 auto;
            padding: 2rem 1rem;
        }

        .header {
            text-align: center;
            margin-bottom: 2rem;
        }

                .header h1 {
            background: linear-gradient(to right,
                    var(--primary-color) 0%,
                    #4A98F2 50%,
                    #3F8DF0 100%);
            color: white;
            padding: 1.5rem 2rem;
            text-align: center;
            font-family: 'Poppins', sans-serif;
            border-radius: 0.75rem;
            box-shadow: var(--shadow-lg);
            letter-spacing: 1px;
            font-weight: 700;
            font-size: 2.25rem;
            position: relative;
            overflow: hidden;
        }

        /* Optional decorative shine animation */
        .header h1::after {
            content: "";
            position: absolute;
            top: 0;
            left: -50%;
            width: 50%;
            height: 100%;
            background: linear-gradient(120deg,
                    transparent 0%,
                    rgba(255, 255, 255, 0.4) 50%,
                    transparent 100%);
            transform: skewX(-20deg);
        }

        .header h1:hover::after {
            animation: shine 1s ease forwards;
        }

        @keyframes shine {
            100% {
                left: 150%;
            }
        }

        .metadata {
            background: var(--bg-white);
            border-radius: 0.75rem;
            padding: 1.5rem;
            margin-bottom: 2rem;
            box-shadow: var(--shadow);
            display: grid;
            grid-template-columns: repeat(auto-fit, minmax(250px, 1fr));
            gap: 1rem;
        }

        .summary {
            background: var(--bg-white);
            border-radius: 0.75rem;
            padding: 1.5rem;
            margin-bottom: 2rem;
            box-shadow: var(--shadow);
        }

        .summary h2 {
            font-size: 1.25rem;
            font-weight: 600;
            margin-bottom: 1rem;
            color: var(--text-primary);
        }

        .summary-grid {
            display: grid;
            grid-template-columns: repeat(auto-fit, minmax(120px, 1fr));
            gap: 1rem;
        }

        .summary-item {
            text-align: center;
            padding: 1rem;
            border-radius: 0.5rem;
            background: var(--bg-light);
        }

        .summary-number {
            font-size: 2rem;
            font-weight: 700;
            margin-bottom: 0.25rem;
        }

        .summary-label {
            font-size: 0.875rem;
            color: var(--text-secondary);
            font-weight: 500;
        }

        .badge-info {
            background: rgba(59, 130, 246, 0.1);
            color: var(--primary-color);
        }

        .badge-validated {
            background: rgba(16, 185, 129, 0.1);
            color: var(--success-color);
        }

        .badge-baseline {
            background: rgba(107, 114, 128, 0.1);
            color: var(--text-secondary);
        }

        .badge {
            display: inline-flex;
            align-items: center;
            gap: 0.25rem;
            padding: 0.25rem 0.75rem;
            border-radius: 9999px;
            font-size: 0.75rem;
            font-weight: 600;
            text-transform: uppercase;
            letter-spacing: 0.05em;
        }

        .badge-success {
            background: rgba(16, 185, 129, 0.1);
            color: var(--success-color);
        }

        .badge-warning {
            background: rgba(245, 158, 11, 0.1);
            color: var(--warning-color);
        }

        .badge-error {
            background: rgba(239, 68, 68, 0.1);
            color: var(--error-color);
        }

        .badge-enabled {
            background: rgba(16, 185, 129, 0.1);
            color: var(--success-color);
        }

        .badge-disabled {
            background: rgba(107, 114, 128, 0.1);
            color: var(--text-secondary);
        }

        .search-container {
            margin-bottom: 1.5rem;
        }

        .search-input {
            width: 100%;
            max-width: 400px;
            padding: 0.75rem 1rem;
            border: 2px solid var(--border-color);
            border-radius: 0.5rem;
            font-size: 1rem;
            transition: border-color 0.2s;
        }

        .search-input:focus {
            outline: none;
            border-color: var(--primary-color);
        }

        .table-container {
            background: var(--bg-white);
            border-radius: 0.75rem;
            overflow: auto;
            box-shadow: var(--shadow);
            margin-bottom: 2rem;
        }

        .table {
            width: 100%;
            border-collapse: collapse;
        }

        .table thead {
            background: var(--bg-light);
            position: sticky;
            top: 0;
            z-index: 10;
        }

        .table th {
            padding: 0.75rem;
            text-align: left;
            font-weight: 600;
            color: var(--text-primary);
            border-bottom: 1px solid var(--border-color);
            font-size: 0.875rem;
        }

        .table td {
            padding: 0.75rem;
            border-bottom: 1px solid var(--border-color);
            vertical-align: top;
            font-size: 0.875rem;
        }

        .table td .output-content {
            overflow: visible;
        }

        .table tbody tr {
            transition: background-color 0.2s;
        }

        .table tbody tr:hover {
            background: var(--bg-light);
        }

        .command-code {
            font-family: 'Monaco', 'Menlo', 'Ubuntu Mono', monospace;
            background: var(--bg-light);
            padding: 0.25rem 0.5rem;
            border-radius: 0.25rem;
            font-size: 0.8rem;
            white-space: pre-wrap;
        }

        .output-toggle {
            background: var(--primary-color);
            color: white;
            border: none;
            padding: 0.4rem 0.8rem;
            border-radius: 0.375rem;
            font-size: 0.8rem;
            cursor: pointer;
            transition: background-color 0.2s;
        }

        .output-toggle:hover {
            background: #2563eb;
        }

        .output-content {
            display: none;
            white-space: pre;
            margin-top: 0.75rem;
            padding: 1rem;
            background: #f8fafc;
            border-radius: 0.5rem;
            border-left: 4px solid var(--primary-color);
            overflow-x: auto;
        }

        .output-content.show {
            display: block;
        }

        .output-content pre {
            font-family: 'Monaco', 'Menlo', 'Ubuntu Mono', monospace;
            font-size: 0.8rem;
            line-height: 1.5;
            white-space: pre;
            overflow-x: auto;
            margin: 0;
        }

        .actions {
            display: flex;
            gap: 1rem;
            justify-content: center;
            flex-wrap: wrap;
        }

        .btn {
            padding: 0.75rem 1.5rem;
            border: none;
            border-radius: 0.5rem;
            font-size: 1rem;
            font-weight: 600;
            cursor: pointer;
            transition: all 0.2s;
            text-decoration: none;
            display: inline-flex;
            align-items: center;
            gap: 0.5rem;
        }

        .btn-primary {
            background: var(--primary-color);
            color: white;
        }

        .btn-primary:hover {
            background: #2563eb;
            transform: translateY(-1px);
            box-shadow: var(--shadow-lg);
        }

        .btn-secondary {
            background: var(--bg-white);
            color: var(--text-primary);
            border: 2px solid var(--border-color);
        }

        .btn-secondary:hover {
            background: var(--bg-light);
            transform: translateY(-1px);
            box-shadow: var(--shadow-lg);
        }

        .status-icon {
            width: 0.75rem;
            height: 0.75rem;
            border-radius: 50%;
            display: inline-block;
            margin-right: 0.5rem;
        }

        .status-success .status-icon {
            background: var(--success-color);
        }

        .status-warning .status-icon {
            background: var(--warning-color);
        }

        .status-error .status-icon {
            background: var(--error-color);
        }

        @media (max-width: 768px) {
            .container {
                padding: 1rem 0.5rem;
            }

            .header h1 {
                font-size: 2rem;
            }

            .table-container {
                overflow-x: auto;
            }

            .table {
                min-width: 1200px;
            }

            .actions {
                flex-direction: column;
                align-items: center;
            }

            .btn {
                width: 100%;
                max-width: 300px;
                justify-content: center;
            }
        }

        @media print {
            .search-container,
            .actions,
            .output-toggle {
                display: none !important;
            }

            .output-content {
                display: block !important;
            }

            body {
                background: white;
            }

            .table-container,
            .metadata,
            .summary {
                box-shadow: none;
                border: 1px solid var(--border-color);
            }
        }

        .legend {
            background: var(--bg-white);
            border-radius: 0.75rem;
            padding: 1.5rem;
            margin-bottom: 2rem;
            box-shadow: var(--shadow);
        }

        .legend h2 {
            font-size: 1.25rem;
            font-weight: 600;
            margin-bottom: 1rem;
            color: var(--text-primary);
        }

        .legend-grid {
            display: grid;
            grid-template-columns: repeat(auto-fit, minmax(300px, 1fr));
            gap: 1rem;
        }

        .legend-item {
            display: flex;
            align-items: center;
            gap: 1rem;
            padding: 0.75rem;
            border-radius: 0.5rem;
            background: var(--bg-light);
        }

        .legend-description {
            font-size: 0.875rem;
            color: var(--text-secondary);
            line-height: 1.4;
        }

        @media (max-width: 768px) {
            .legend-grid {
                grid-template-columns: 1fr;
            }

            .legend-item {
                flex-direction: column;
                align-items: flex-start;
                gap: 0.5rem;
            }
        }

        .na-text {
            color: var(--text-secondary);
            font-style: italic;
            white-space: pre-wrap;
        }
                .section-title {
            font-size: 20px;
            font-weight: bold;
            margin: 20px 0 10px;
            color: #333;
        }

                .summary h2 {
            font-size: 1.5rem;
            font-weight: 700;
            /* margin-bottom: 2rem; */
            color: var(--text-primary);
            text-align: center;
        }

        .summary-section {
            background: var(--bg-white);
            border-radius: 0.75rem;
            padding: 1.5rem;
            /* margin-bottom: 2rem; */
            /* box-shadow: var(--shadow); */
        }

        .summary-section h2 {
            font-size: 1.25rem;
            font-weight: 600;
            /* margin-bottom: 1.5rem; */
            color: var(--text-primary);
            display: flex;
            align-items: center;
            gap: 0.5rem;
        }

        .summary-section h2::before {
            content: '';
            width: 4px;
            height: 1.5rem;
            border-radius: 2px;
        }

        .execution-summary h2::before {
            background: var(--primary-color);
        }

        .validation-summary h2::before {
            background: var(--success-color);
        }

        .card-row {
            display: flex;
            flex-wrap: wrap;
            gap: 15px;
        }

        /* ====== CARD BASE DESIGN ====== */
        .card {
            --pop-scale: 1.04;
            --pop-translate: -6px;
            --pop-shadow: 0 8px 20px rgba(0, 0, 0, 0.12);
            flex: 1;
            min-width: 240px;
            height: 150px;
            border-radius: 20px;
            box-shadow: 0 4px 12px rgba(0, 0, 0, 0.06);
            transition: transform 220ms cubic-bezier(.2, .9, .3, 1),
                box-shadow 220ms cubic-bezier(.2, .9, .3, 1);
            transform-origin: center;
            will-change: transform, box-shadow;
            position: relative;
            overflow: hidden;
        }

        .card::after {
            content: "";
            position: absolute;
            right: -40px;
            top: -33%;
            width: 220px;
            height: 220px;
            border-radius: 50%;
            z-index: 0;
            box-shadow: 0 4px 12px rgba(0, 0, 0, 0.05);
        }

        .card:hover,
        .card:focus-visible {
            transform: translateY(var(--pop-translate)) scale(var(--pop-scale));
            box-shadow: var(--pop-shadow);
            z-index: 2;
            /* lifts above siblings */
        }

        /* ====== THEME COLORS ====== */
        .card--default {
            background: linear-gradient(to right, #72BDCC 0%, #53CDC8 74%, #4CD5C5 83%, #49D8C2 100%);
        }

        .card--default::after {
            background: linear-gradient(to right, #69DECE 0%, #5FE7C9 74%, #5CEACA 83%, #55EEC5 100%);
        }

        .card--success {
            background: linear-gradient(to right, #7ECF9F 0%, #5DC981 74%, #4FC274 83%, #46B96A 100%);
        }

        .card--success::after {
            background: linear-gradient(to right, #70D890 0%, #63DB88 74%, #5BDC82 83%, #53D47A 100%);
        }

        .card--failed {
            background: linear-gradient(to right, #E97C7C 0%, #E15C5C 74%, #D94C4C 83%, #CF4343 100%);
        }

        .card--failed::after {
            background: linear-gradient(to right, #F08080 0%, #EB6969 74%, #E45E5E 83%, #DB5555 100%);
        }

        .card--warning {
            background: linear-gradient(to right, #F4C67D 0%, #F0B95A 74%, #E8AD4A 83%, #E2A23C 100%);
        }

        .card--warning::after {
            background: linear-gradient(to right, #F9D18A 0%, #F6C76F 74%, #F1BC5E 83%, #EBB14E 100%);
        }

        .card--info {
            background: linear-gradient(to right, #7AB6F9 0%, #5DA4F5 74%, #4A98F2 83%, #3F8DF0 100%);
        }

        .card--info::after {
            background: linear-gradient(to right, #8BC1FB 0%, #6EB0F7 74%, #5AA5F4 83%, #4B9BF2 100%);
        }

        /* ====== CARD CONTENT ====== */
        .card-content {
            position: relative;
            z-index: 1;
            height: 100%;
            display: flex;
            flex-direction: column;
            justify-content: space-between;
            padding: 10px;
        }

        .title {
            font-size: 20px;
            font-weight: bolder;
            color: rgba(255, 255, 255, 0.85);
            text-shadow: 0 1px 3px rgba(0, 0, 0, 0.1);
        }

        .subtitle {
            font-size: 15px;
            margin-top: 2px;
            color: rgba(255, 255, 255, 0.80);
            text-shadow: 0 1px 3px rgba(0, 0, 0, 0.1);
        }

        .counter {
            font-family: 'Montserrat', sans-serif;
            font-size: 45px;
            font-weight: bold;
            align-self: flex-end;
            margin-bottom: 10px;
            color: #fff;
            text-shadow: 0 1px 3px rgba(0, 0, 0, 0.1);
        }

        /* Layout each metadata item as icon + text stack */
        .metadata-item {
            display: flex;
            align-items: center;
            /* aligns icon vertically with text stack */
            gap: 0.75rem;
            padding: 0.5rem 0;
        }

        /* Icon styling */
        .metadata-item .meta-icon {
            font-size: 1.5rem;
            /* bigger than text */
            color: var(--primary-color);
            flex-shrink: 0;
            /* prevent icon from shrinking */
        }

        /* Stack label and value vertically */
        .metadata-text {
            display: flex;
            flex-direction: column;
            line-height: 1.2;
        }

        /* Value: bigger and bolder */
        .metadata-value {
            font-size: 1.1rem;
            font-weight: 600;
            color: var(--text-primary);
        }

        /* Label: smaller and secondary color */
        .metadata-label {
            font-size: 0.85rem;
            color: var(--text-secondary);
            font-weight: 500;
        }
    </style>
</head>'''
    return header_part1 + head_title + header_part2

javascripts = r"""
    <script>
        function toggleOutput(button) {
            const outputContent = button.nextElementSibling;
            const isVisible = outputContent.classList.contains('show');
            
            if (isVisible) {
                outputContent.classList.remove('show');
                button.textContent = button.textContent.includes('Details') ? 'View Details' : 'View Output';
            } else {
                outputContent.classList.add('show');
                button.textContent = button.textContent.includes('Details') ? 'Hide Details' : 'Hide Output';
            }
        }

        function filterTable() {
            const searchInput = document.getElementById('searchInput');
            const table = document.getElementById('reportTable');
            const rows = table.getElementsByTagName('tbody')[0].getElementsByTagName('tr');
            const searchTerm = searchInput.value.toLowerCase();

            for (let i = 0; i < rows.length; i++) {
                const row = rows[i];
                const cells = row.getElementsByTagName('td');
                let found = false;

                for (let j = 0; j < cells.length; j++) {
                    const cellText = cells[j].textContent.toLowerCase();
                    if (cellText.includes(searchTerm)) {
                        found = true;
                        break;
                    }
                }

                row.style.display = found ? '' : 'none';
            }
        }

        function exportToXLSX() {
            // Create workbook and worksheet
            const wb = XLSX.utils.book_new();
            
            // Get table data
            const table = document.getElementById('reportTable');
            const rows = table.querySelectorAll('tr');
            const data = [];
            
            // Add headers
            const headers = ['Command', 'Description', 'Execution Status', 'Reason of Failure', 'Validation Set', 'Validation Criteria', 'Validation Status', 'Validation Conclusion'];
            data.push(headers);
            
            // Add data rows
            const bodyRows = table.querySelectorAll('.row-data');
            bodyRows.forEach(row => {
                if (row.style.display !== 'none') { // Only include visible rows
                    const cells = row.querySelectorAll('td');
                    console.log(cells);
                    const rowData = [
                        cells[0].textContent.trim(), // Command
                        cells[1].textContent.trim(), // Description
                        cells[2].textContent.trim().replace(/\s+/g, ' '), // Execution Status
                        cells[3].textContent.trim(), // Reason of Failure
                        cells[4].textContent.trim(), // Validation Set
                        cells[5].textContent.trim(), // Validation Criteria
                        cells[6].textContent.trim().replace(/\s+/g, ' '), // Validation Status
                        cells[7].querySelector('pre') ? cells[7].querySelector('pre').textContent.trim() : cells[7].textContent.trim(), // Validation Conclusion
                        // cells[8].querySelector('pre') ? cells[8].querySelector('pre').textContent.trim() : 'No output' // Raw Command Output
                    ];
                    data.push(rowData);
                }
            });
            
            // Create worksheet
            const ws = XLSX.utils.aoa_to_sheet(data);
            
            // Set column widths
            ws['!cols'] = [
                { width: 25 }, // Command
                { width: 20 }, // Description
                { width: 15 }, // Execution Status
                { width: 25 }, // Reason of Failure
                { width: 12 }, // Validation Set
                { width: 25 }, // Validation Criteria
                { width: 15 }, // Validation Status
                { width: 30 }, // Validation Conclusion
                // { width: 50 }  // Raw Command Output
            ];
            
            // Add worksheet to workbook
            XLSX.utils.book_append_sheet(wb, ws, 'Validation Report');
            
            // Generate filename with timestamp
            const timestamp = new Date().toISOString().slice(0, 19).replace(/:/g, '-');
            const filename = `Automated_Precheck_Report_${timestamp}.xlsx`;
            
            // Save file
            XLSX.writeFile(wb, filename);
        }

        // Add event listener for search
        document.getElementById('searchInput').addEventListener('input', filterTable);

        // Add keyboard shortcut for search
        document.addEventListener('keydown', function(e) {
            if (e.ctrlKey && e.key === 'f') {
                e.preventDefault();
                document.getElementById('searchInput').focus();
            }
        });
    </script>
    <script src="https://cdnjs.cloudflare.com/ajax/libs/xlsx/0.18.5/xlsx.full.min.js"></script>
"""

def generate_report_header(report_type = "Automatically Generated Report"):
    return f'''
        <header class="header">
            <h1>{report_type}</h1>
        </header>
'''

def add_report_metadata(request_id, nodename = "Ericsson MSS", report_time = datetime.now().strftime("%Y-%m-%d %H:%M:%S")):
    return f'''<div class="metadata">
  <div class="metadata-item">
    <span class="meta-icon">📅</span>
    <div class="metadata-text">
      <span class="metadata-value">{report_time}</span>
      <span class="metadata-label">Generated on</span>
    </div>
  </div>
  <div class="metadata-item">
    <span class="meta-icon">🛒</span>
    <div class="metadata-text">
      <span class="metadata-value">{request_id}</span>
      <span class="metadata-label">MANO Request ID</span>
    </div>
  </div>
  <div class="metadata-item">
    <span class="meta-icon">🖥️</span>
    <div class="metadata-text">
      <span class="metadata-value">{nodename}</span>
      <span class="metadata-label">Node</span>
    </div>
  </div>
</div>'''

def add_report_summary(total_commands, success_commands, failed_commands, validation_enabled, validation_passed, validation_failed, validation_warning, info_only):
    return f'''
            <div class="summary">
            <h2>Report Summary</h2>
            <div class="summary-section execution-summary"><h2>Command Execution Summary</h2></div>
            <div class="card-row">
                <div class="card card--default">
                    <div class="card-content">
                        <div>
                            <div class="title">Total Commands</div>
                            <div class="subtitle">🗲 Executed</div>
                        </div>
                        <div class="counter">{total_commands}</div>
                    </div>
                </div>
                <div class="card card--success">
                    <div class="card-content">
                        <div>
                            <div class="title">Command Success</div>
                            <div class="subtitle">✔ Completed</div>
                        </div>
                        <div class="counter">{success_commands}</div>
                    </div>
                </div>
                <div class="card card--failed">
                    <div class="card-content">
                        <div>
                            <div class="title">Command Failed</div>
                            <div class="subtitle">✖ Errors</div>
                        </div>
                        <div class="counter">{failed_commands}</div>
                    </div>
                </div>
            </div>

            <!-- Validation Summary -->
            <div class="summary-section validation-summary"><h2>Validation Summary</h2></div>
            <div class="card-row">
                <div class="card card--default">
                    <div class="card-content">
                        <div>
                            <div class="title">Total Validations</div>
                            <div class="subtitle">☑ Configured in Template</div>
                        </div>
                        <div class="counter">{validation_enabled}</div>
                    </div>
                </div>
                <div class="card card--success">
                    <div class="card-content">
                        <div>
                            <div class="title">Validation Success</div>
                            <div class="subtitle">✔ All Commands</div>
                        </div>
                        <div class="counter">{validation_passed}</div>
                    </div>
                </div>
                <div class="card card--failed">
                    <div class="card-content">
                        <div>
                            <div class="title">Validation Failed</div>
                            <div class="subtitle">✖ Critical Mismatch</div>
                        </div>
                        <div class="counter">{validation_failed}</div>
                    </div>
                </div>
                <div class="card card--warning">
                    <div class="card-content">
                        <div>
                            <div class="title">Validation Warnings</div>
                            <div class="subtitle">⚠︎ Needs Attention</div>
                        </div>
                        <div class="counter">{validation_warning}</div>
                    </div>
                </div>
                <div class="card card--info">
                    <div class="card-content">
                        <div>
                            <div class="title">Info Only</div>
                            <div class="subtitle">ⓘ Only Output Displayed</div>
                        </div>
                        <div class="counter">{info_only}</div>
                    </div>
                </div>
            </div>
        </div>
'''

validation_legends = '''
        <div class="legend">
            <h2>Validation Set Legend</h2>
            <div class="legend-grid">
                <div class="legend-item">
                    <span class="badge badge-enabled">True</span>
                    <span class="legend-description">Command output is actively validated against defined criteria</span>
                </div>
                <div class="legend-item">
                    <span class="badge badge-disabled">False</span>
                    <span class="legend-description">Informational only; no validation applied to command output</span>
                </div>
            </div>
        </div>
'''

search_container = '''
        <div class="search-container">
            <input 
                type="text" 
                class="search-input" 
                placeholder="Search commands, descriptions, or criteria..."
                id="searchInput"
            >
        </div>
'''

table_headers = '''
                <thead>
                    <tr>
                        <th>Command</th>
                        <th>Description</th>
                        <th>Execution Status</th>
                        <th>Reason of Failure</th>
                        <th>Validation Set</th>
                        <th>Validation Criteria</th>
                        <th>Validation Status</th>
                        <th>Validation Conclusion</th>
                        <th>Raw Output</th>
                    </tr>
                </thead>
'''

# Step 1: Read JSON data
# with open("precheck_output_file.json", "r", encoding="utf-8") as f:
#     data = json.load(f)


def create_summary(data):
    total_commands = 0
    success_commands = 0
    failed_commands = 0
    validation_enabled = 0
    validation_passed = 0
    validation_failed = 0
    validation_warning = 0
    info_only = 0
    for command, command_details in data.items():
        total_commands += 1
        if command_details["success"]:
            success_commands += 1
        else:
            failed_commands += 1
        if command_details["validate"] or command_details.get("compare", False):
            validation_enabled += 1

        if str(command_details["validation_status"]).lower() == "success":
            validation_passed += 1
        elif str(command_details["validation_status"]).lower() == "failed":
            validation_failed += 1
        elif str(command_details["validation_status"]).lower() == "warning":
            validation_warning += 1
        elif str(command_details["validation_status"]).lower() == "skipped":
            info_only += 1
    return add_report_summary(total_commands, success_commands, failed_commands, validation_enabled, validation_passed, validation_failed, validation_warning, info_only)

def validation_detail(validation_status, validation_info):
    if str(validation_status).strip().lower() == "success" or str(validation_status).strip().lower() == "skipped":
        return f'<span class="na-text">{validation_info}</span>'
    else:
        return f'''
                            <button class="output-toggle" onclick="toggleOutput(this)">View Details</button>
                            <div class="output-content">
                                <pre>{validation_info}</pre>
                            </div>
'''


def generate_table_row(command, description, success, failure_reason, validation_set, validation_criteria, validation_status, validation_failure_detail, raw_output):
    return f'''
                    <tr class="row-data">
                        <td><code class="command-code">{command}</code></td>
                        <td>{'#N/A' if not description else description}</td>
                        <td>
                            <span class="badge {'badge-success status-success' if success else 'badge-error status-error'}">
                                <span class="status-icon"></span>
                                {"Success" if success else "Failed"}
                            </span>
                        </td>
                        <td><span class="na-text">{failure_reason}</span></td>
                        <td><span class="badge {'badge-enabled' if validation_set else 'badge-disabled'}">{'True' if validation_set else 'False'}</span></td>
                        <td>{validation_criteria}</td>
                        <td>
                            <span class="badge {'badge-success status-success' if str(validation_status).strip().lower() == "success" or str(validation_status).strip().lower() == "skipped" else 'badge-warning status-warning' if str(validation_status).strip().lower() == "warning" else 'badge-error status-error'}">
                                <span class="status-icon"></span>
                                {str(validation_status).strip()}
                            </span>
                        </td>
                        <td>
                        {validation_detail(validation_status, validation_failure_detail)}
                        </td>
                        <td>
                            <button class="output-toggle" onclick="toggleOutput(this)">View Output</button>
                            <div class="output-content">
                                <pre>{raw_output}</pre>
                            </div>
                        </td>
                    </tr>
'''


def generate_table_rows(data):
    table_rows = list()
    for command, command_details in data.items():
        table_rows.append(generate_table_row(command, 
                                            description=command_details['description']
                                            , success=command_details['success']
                                            , failure_reason='#N/A' if command_details['success'] else f"{command_details['reason']}, {command_details['failure']}"
                                            , validation_set=command_details['validate']
                                            , validation_criteria=command_details['validation_criteria']
                                            , validation_status=command_details['validation_status']
                                            , validation_failure_detail=command_details['validation_failure_reason']
                                            , raw_output=command_details['output']
                                            )
                      )

    return table_rows

def create_html_report(report_title, data, nodename, timestamp, request_id, output_html_file, activity_info):
    html_head_code = get_head(report_title)
    print(f"INFO::=> Added HTML headers with HTML Title: {report_title}")
    html_report_headers = generate_report_header(f"{activity_info} Report")
    print(f"INFO::=> Added HTML report headers with Report Title: {report_title}")
    html_report_metadata = add_report_metadata(request_id, nodename, timestamp)
    print(f"INFO::=> Added HTML report metadata section with Request ID: {request_id}, Node Name: {nodename}, Timestamp: {timestamp}")
    html_summary_section = create_summary(data)
    print(f"INFO::=> Added HTML summary section with Report Summary")
    html_table_rows = generate_table_rows(data)
    print(f"INFO::=> Added {len(html_table_rows)} HTML table rows with Report Data")
    joined_rows = '\n'.join(html_table_rows)
    html_filled = f'''
    <!DOCTYPE html>
    <html lang="en">
    {html_head_code}
    <body>
        <div class="container">
            {html_report_headers}
            {html_report_metadata}
            {html_summary_section}
            {validation_legends}
            {search_container}
            <div class="table-container">
                <table class="table" id="reportTable">
                    {table_headers}
                    <tbody>
                      {joined_rows}   
                    </tbody>
                </table>
            </div>
            <div class="actions">
                <button class="btn btn-primary" onclick="window.print()">
                    🖨️ Print Report
                </button>
                <button class="btn btn-secondary" onclick="exportToXLSX()">
                    📊 Export as XLSX
                </button>
            </div>
        </div>
        {javascripts}
    </body>
    </html>
    '''
    print(f"INFO::=> Generated HTML report with {len(html_table_rows)} table rows")

    # Step 5: Save final HTML
    try:
        with open(output_html_file, "w", encoding="utf-8") as f:
            f.write(html_filled)
    except Exception as e:
        print(f"EXCEPTION::=> Error while saving HTML report {output_html_file}: {e}")
        raise
    else:
        print(f"INFO::=> HTML report data written to: {output_html_file}")
    finally:
        if f is not None:
            f.close()

# Function to validate if file is a file and it exists
def validate_file(file_path: str) -> str:
    if not os.path.exists(file_path):
        raise argparse.ArgumentTypeError(f"EXCEPTION::=> File '{file_path}' does not exist")
    
    if not os.path.isfile(file_path):
        raise argparse.ArgumentTypeError(f"EXCEPTION::=> '{file_path}' is not a file")
    
    return file_path

# Function to check if parent directory of provided file exists and is writable
def validate_output_file(file_path: str) -> str:
    # Check if directory exists and is writable
    directory = os.path.dirname(os.path.abspath(file_path))
    
    if not os.path.exists(directory):
        try:
            os.makedirs(directory, exist_ok=True)
        except Exception as e:
            raise argparse.ArgumentTypeError(f"EXCEPTION::=> Cannot create directory for output file '{file_path}': {e}")
    
    if not os.access(directory, os.W_OK):
        raise argparse.ArgumentTypeError(f"EXCEPTION::=> Directory '{directory}' is not writable")
    
    # If file exists, check if it's writable
    if os.path.exists(file_path) and not os.access(file_path, os.W_OK):
        raise argparse.ArgumentTypeError(f"EXCEPTION::=> Output file '{file_path}' is not writable")
    
    return file_path

# Validate file is a file and exists and is a valid json file
def validate_json_file(file_path: str) -> str:
    if not os.path.exists(file_path):
        raise argparse.ArgumentTypeError(f"EXCEPTION::=> File '{file_path}' does not exist")
    
    if not os.path.isfile(file_path):
        raise argparse.ArgumentTypeError(f"EXCEPTION::=> '{file_path}' is not a file")
    
    # Check if it's a valid JSON file
    try:
        with open(file_path, 'r', encoding='utf-8') as f:
            json.load(f)
    except json.JSONDecodeError as e:
        raise argparse.ArgumentTypeError(f"EXCEPTION::=> '{file_path}' is not a valid JSON file: {e}")
    except Exception as e:
        raise argparse.ArgumentTypeError(f"EXCEPTION::=> Cannot read JSON file '{file_path}': {e}")
    
    return file_path

def get_user_arguments():
    parser = argparse.ArgumentParser()
    parser.add_argument("--input-json", help="Path to input json file to be converted to html report", type=validate_json_file, required=True)
    parser.add_argument("--output-html", help="Path to output html file", type=validate_output_file, required=True)
    parser.add_argument("--nodename", help="Name of the node for which the report is being generated", default="Unknown Nodename")
    parser.add_argument("--timestamp", help="Timestamp for the report", default=datetime.now().strftime("%Y-%m-%d %H:%M:%S"))
    parser.add_argument("--request-id", help="Request ID for the report", required=True)
    parser.add_argument("--report-title", help="Title of the report", default="Machine-Generated Analysis Report")
    parser.add_argument("--activity", help="Type of activity shown in the report", required=True)
    args = parser.parse_args()
    return args

if __name__ == '__main__':
    try:
        args = get_user_arguments()
        with open(args.input_json, "r", encoding="utf-8") as f:
            data = json.load(f)
        
        # Set output file
        output_html_file = f"{Path(args.output_html).with_suffix('.html').stem}_{args.request_id}.html"
        output_html_file = Path(Path(args.output_html).parent / Path(output_html_file)).absolute()

        create_html_report(args.report_title, data, args.nodename, args.timestamp, args.request_id, output_html_file, args.activity)
    except Exception as e:
        print(f"EXCEPTION::=> ERROR: FAILED TO GENERATE HTML REPORT: {e.__class__.__name__}: {e}", file=sys.stderr)
        sys.exit(1)
    else:
        print(f"SUCCESS::=> HTML REPORT GENERATED SUCCESSFULLY: {output_html_file}")
        sys.exit(0)
