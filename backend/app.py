from flask import Flask
from flask_cors import CORS
from config.settings import Config
from routes.api_routes import api_bp
from utils.responses import fail


def create_app() -> Flask:
    app = Flask(__name__)
    app.config["MAX_CONTENT_LENGTH"] = Config.MAX_CONTENT_LENGTH
    CORS(app, resources={r"/api/*": {"origins": "*"}})
    app.register_blueprint(api_bp)

    @app.errorhandler(404)
    def not_found(_err):
        return fail("Endpoint not found", 404)

    @app.errorhandler(413)
    def payload_too_large(_err):
        return fail("Uploaded file exceeds 10 MB limit", 413)

    @app.errorhandler(500)
    def server_error(_err):
        return fail("Internal server error", 500)

    return app


app = create_app()

if __name__ == "__main__":
    app.run(host="0.0.0.0", port=5000, debug=Config.DEBUG)
