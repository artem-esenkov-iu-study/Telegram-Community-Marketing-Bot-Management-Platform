import {Link} from "react-router-dom";
import "../components/ui/Button.css";


function NotFoundPage() {

    return (

        <div style={{
            display: "flex",
            flexDirection: "column",
            alignItems: "center",
            justifyContent: "center",
            minHeight: "70vh",
            textAlign: "center",
        }}>

            <h1 style={{
                fontSize: "96px",
                color: "#36A9F5",
                margin: 0,
            }}>
                404
            </h1>

            <h2>Page not found</h2>

            <p style={{
                color: "#9EADBA",
                marginBottom: "25px",
            }}>
                The requested page does not exist.
            </p>

            <Link
                to="/"
                className="btn"
                style={{textDecoration: "none"}}
            >
                Back to Dashboard
            </Link>

        </div>

    );

}

export default NotFoundPage;