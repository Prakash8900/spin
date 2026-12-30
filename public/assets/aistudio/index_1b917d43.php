<?php
// admin/index.php (Updated)
session_start();
if (!isset($_SESSION['admin_logged_in']) || $_SESSION['admin_logged_in'] !== true) {
    header('Location: login.php');
    exit;
}
if (isset($_GET['logout'])) {
    session_destroy();
    header('Location: login.php');
    exit;
}
?>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <title>Admin Dashboard</title>
    <style> /* Styling is the same as before */
        body { font-family: Arial, sans-serif; margin: 0; background: #f0f2f5; }
        header { background: #fff; padding: 1rem; box-shadow: 0 2px 4px rgba(0,0,0,0.1); display: flex; justify-content: space-between; align-items: center; }
        .container { padding: 2rem; max-width: 1200px; margin: auto; }
        .card { background: #fff; padding: 1.5rem; margin-bottom: 1rem; border-radius: 8px; box-shadow: 0 2px 4px rgba(0,0,0,0.05); }
        h1, h2, h3 { color: #333; }
        .stats { display: flex; gap: 1rem; }
        .stat-item { flex-grow: 1; text-align: center; background: #eef; padding: 1rem; border-radius: 5px; }
        table { width: 100%; border-collapse: collapse; margin-top: 1rem; }
        th, td { padding: 0.8rem; border: 1px solid #ddd; text-align: left; }
        th { background: #f7f7f7; }
        .actions button { padding: 5px 10px; margin-right: 5px; cursor: pointer; border-radius: 4px; }
        .approve { background-color: #28a745; color: white; border: none; }
        .reject { background-color: #dc3545; color: white; border: none; }
        .user-management input, .user-management button { padding: 8px; border-radius: 4px; border: 1px solid #ccc; }
        #user-details { margin-top: 1rem; padding: 1rem; background: #f9f9f9; border-radius: 5px; }
    </style>
</head>
<body>
    <header>
        <h1>Admin Panel</h1>
        <a href="?logout=true">Logout</a>
    </header>

    <div class="container">
        <div class="card">
            <h2>Dashboard</h2>
            <div class="stats">
                <div class="stat-item"><h3>Total Users</h3><p id="total-users">Loading...</p></div>
                <div class="stat-item"><h3>Pending Withdrawals</h3><p id="pending-withdrawals">Loading...</p></div>
            </div>
        </div>

        <div class="card">
            <h2>Pending Withdrawal Requests</h2>
            <table id="requests-table">
                <thead><tr><th>Req. ID</th><th>Username</th><th>Amount</th><th>Method</th><th>Details</th><th>Date</th><th>Actions</th></tr></thead>
                <tbody></tbody>
            </table>
        </div>

        <div class="card">
            <h2>All Users List</h2>
            <table id="all-users-table">
                <thead><tr><th>User ID</th><th>Username</th><th>Points</th><th>Registered On</th></tr></thead>
                <tbody></tbody>
            </table>
        </div>

        <div class="card user-management">
            <h2>User Management</h2>
            <div>
                <input type="text" id="search-username" placeholder="Enter username to find">
                <button id="find-user-btn">Find User</button>
            </div>
            <div id="user-details" style="display:none;">
                <h3>User Info</h3>
                <p><strong>Username:</strong> <span id="user-info-username"></span></p>
                <p><strong>Current Points:</strong> <span id="user-info-points"></span></p>
                <input type="hidden" id="user-info-id">
                <hr>
                <h3>Update Points</h3>
                <input type="number" id="points-change" placeholder="e.g., 500 (add) or -100 (deduct)">
                <button id="update-points-btn">Update Points</button>
            </div>
        </div>
    </div>

<script>
document.addEventListener('DOMContentLoaded', function() {
    const api_url = 'api.php';

    function loadDashboard() {
        // Fetch stats and pending requests
        fetch(api_url, { method: 'POST', headers: {'Content-Type': 'application/x-www-form-urlencoded'}, body: 'action=get_dashboard_data' })
        .then(res => res.json()).then(data => {
            if(data.success) {
                document.getElementById('total-users').textContent = data.total_users;
                document.getElementById('pending-withdrawals').textContent = data.pending_count;
                const tableBody = document.getElementById('requests-table').querySelector('tbody');
                tableBody.innerHTML = '';
                data.requests.forEach(req => {
                    const row = `<tr><td>${req.withdrawal_id}</td><td>${req.username}</td><td>${req.amount_points}</td><td>${req.method}</td><td>${req.details}</td><td>${new Date(req.request_timestamp).toLocaleString()}</td><td class="actions"><button class="approve" data-id="${req.withdrawal_id}">Approve</button><button class="reject" data-id="${req.withdrawal_id}">Reject</button></td></tr>`;
                    tableBody.innerHTML += row;
                });
            }
        });

        // Fetch all users list
        fetch(api_url, { method: 'POST', headers: {'Content-Type': 'application/x-www-form-urlencoded'}, body: 'action=get_all_users' })
        .then(res => res.json()).then(data => {
            if(data.success) {
                const usersTableBody = document.getElementById('all-users-table').querySelector('tbody');
                usersTableBody.innerHTML = '';
                data.users.forEach(user => {
                    const row = `<tr><td>${user.user_id}</td><td>${user.username}</td><td>${user.points}</td><td>${new Date(user.created_at).toLocaleString()}</td></tr>`;
                    usersTableBody.innerHTML += row;
                });
            }
        });
    }

    // Process withdrawal logic remains the same
    document.getElementById('requests-table').addEventListener('click', function(e) {
        if (e.target.classList.contains('approve') || e.target.classList.contains('reject')) {
            const id = e.target.dataset.id;
            const action = e.target.classList.contains('approve') ? 'approved' : 'rejected';
            let reason = '';
            if (action === 'rejected') {
                reason = prompt("Reason for rejection (sent to user):");
                if (reason === null || reason.trim() === '') { alert("Rejection reason cannot be empty."); return; }
            }
            fetch(api_url, { method: 'POST', headers: {'Content-Type': 'application/x-www-form-urlencoded'}, body: `action=process_withdrawal&id=${id}&status=${action}&reason=${encodeURIComponent(reason)}`})
            .then(res => res.json()).then(data => {
                alert(data.message);
                if (data.success) { loadDashboard(); }
            });
        }
    });

    // Find User & Update Points logic remains the same
    document.getElementById('find-user-btn').addEventListener('click', function() {
        const username = document.getElementById('search-username').value;
        if (!username) return;
        fetch(api_url, { method: 'POST', headers: {'Content-Type': 'application/x-www-form-urlencoded'}, body: `action=find_user&username=${username}`})
        .then(res => res.json()).then(data => {
            if (data.success) {
                document.getElementById('user-info-id').value = data.user.user_id;
                document.getElementById('user-info-username').textContent = data.user.username;
                document.getElementById('user-info-points').textContent = data.user.points;
                document.getElementById('user-details').style.display = 'block';
            } else {
                alert(data.message);
                document.getElementById('user-details').style.display = 'none';
            }
        });
    });
    document.getElementById('update-points-btn').addEventListener('click', function() {
        const userId = document.getElementById('user-info-id').value;
        const pointsChange = document.getElementById('points-change').value;
        if (!userId || !pointsChange) { alert('User ID or points value is missing.'); return; }
        fetch(api_url, { method: 'POST', headers: {'Content-Type': 'application/x-www-form-urlencoded'}, body: `action=update_points&user_id=${userId}&points=${pointsChange}`})
        .then(res => res.json()).then(data => {
            alert(data.message);
            if (data.success) {
                document.getElementById('user-info-points').textContent = data.new_points;
                document.getElementById('points-change').value = '';
                loadDashboard(); // Refresh all data
            }
        });
    });
    
    loadDashboard(); // Initial load
});
</script>
</body>
</html>