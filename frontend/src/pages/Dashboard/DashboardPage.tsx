import {Link} from "react-router-dom";
import {useState} from "react";
import {usePageLoad} from "../../components/usePageLoad";
import {getDashboardStats} from "../../services/dashboardService";
import type {DashboardStats} from "../../models/DashboardStats";
import "../../components/ui/Dashboard.css";
import "../../components/ui/Button.css";

function DashboardPage() {

    const [stats, setStats] = useState<DashboardStats | null>(null);

    const state = usePageLoad(getDashboardStats, setStats);

    if (state || !stats) return state;

    return (
        <div>
            <h1>Dashboard</h1>
        
            <div className="dashboard-grid">

                <div style={cardStyle}>
                    <h3>Active communities</h3>
                    <h1>{stats.activeCommunities}</h1>
                    <div style={{marginTop: "15px"}}>                     
                        <Link
                            to="/communities"
                            style={{
                                color: "#ffffff",
                                textDecoration: "none",
                            }}
                        >  
                            Manage communities →
                        </Link>
                    </div>
                </div>

                <div style={cardStyle}>
                    <h3>Active bots</h3>
                    <h1>{stats.activeBots}</h1>
                    <div style={{marginTop: "15px"}}>                     
                        <Link
                            to="/bots"
                            style={{
                                color: "#ffffff",
                                textDecoration: "none",
                            }}
                        >  
                            Manage bots →
                        </Link>
                    </div>
                </div>

                <div style={cardStyle}>
                    <h3>Total subscribers</h3>    
                    <h1>{stats.totalSubscribers}</h1>
                </div>

                <div style={cardStyle}>
                    <h3>Active campaigns</h3>
                    <h1>{stats.activeCampaigns}</h1>
                </div>

            </div>
        </div>
    );

}

const cardStyle = {
    backgroundColor: "#17212B",
    padding: "24px",
    borderRadius: "12px",
};

export default DashboardPage;