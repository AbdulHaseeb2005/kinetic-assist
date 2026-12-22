package com.kineticassist.app.models;

public class ReviewRequestBody {
    public int rating;
    public String comment;
    public String tags;

    public ReviewRequestBody(int rating, String comment, String tags) {
        this.rating = rating;
        this.comment = comment;
        this.tags = tags;
    }
}
